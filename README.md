# Java Spring Project

This test covers Spring basics, basic version control with git[^1] as well as some
algorithm solving skills.

## General

* If, at any given time, you have a question, write us an email[^2] or visit the helpdesk[^3].
* We expect you to use at least Java SE 25.
* Do not use LLM-based code generation (ChatGPT, Claude, Copilot Chat, Cursor, similar tools). Plain IDE autocomplete is fine. We do test your submission for AI-assisted code.
* All task work starts from the `master` branch. Create a branch for each task, e.g., `task/01-algorithm`. You are allowed to merge between task/feature branches (useful when a later task builds on an earlier one).
* When you have finished a task, or just want some intermediate feedback, open a merge request from your task branch back to `master`. Mark it as a *Draft* (prefix the title with `Draft:`) while still in progress, and assign it to your supervisor or to the GitLab user `@expertsieve`. Remove the `Draft:` prefix once you consider the task done.
* If you cannot finish a task or hit an issue you cannot resolve, explain it in the merge request description and/or in this `README`.
* If you really can't make it using git, please contact our support[^2].
* Please use a build system, e.g., Maven or Gradle, AND leave some documentation about how to build and run your solution. `build.sh` and `start.sh` scripts are welcome.
* Feel free to use additional libraries as long as they do not solve the core problem for you. This test is to assess your algorithm solving skills.

# Tasks

## Task 1 - The Algorithm

Suppose we have some input data describing relationships between nodes over
multiple generations. The input data is formatted as a list of
(parent, child) pairs, where each individual is assigned a unique integer
identifier.

For example, in this diagram, 3 is a child of 10 and 2, and 5 is a child of 4:

```
10  2   4
 \ /   / \
  3   5   8
   \ / \   \
    6   17   9
```

Sample graph as input data

```java
// Java sample code, no need to use it as-is
int[][] parentChildPairs = new int[][] {
    {10, 3}, {2, 3}, {3, 6}, {5, 6}, {5, 17},
    {4, 5}, {4, 8}, {8, 9}
};
```

Write a function that takes this data as input and returns two "collections":

* one containing all individuals with zero known parents, and
* one containing all individuals with exactly one known parent.

Sample output for the sample graph

```
Zero parents: 10, 2, 4
One parent: 5, 17, 8, 9
```

Test your solution.

### Clarifications

* Please do not implement your solution in the `main` function.
* Output order is irrelevant.
* The IDs are not guaranteed to be contiguous.
* The input is not necessarily a connected graph. There may be >3 generations.
* No node in the input set will have more than two parents, nor will there be duplicate entries.
* No node in the input is their own parent.
* The size of the graph is not limited. If a limit is needed, it shall be 1 million pairs.
* There are no cycles in the input.
* No node may appear twice via different ancestry paths from the same descendant. That is, individual A may not be descended from individual B through both of the separate individuals C and D.
* Solution methods returning a String will be always wrong.
* Think about complexities.


## Task 2 - Complex relationships

Based on Task 1, write a function that, for two given individuals in our dataset, returns `true` if and only if they share at least one known ancestor.


Example based on the sample graph of Task 1, two nodes as input:
```
[3, 8] => false
[5, 8] => true
[6, 8] => true
[6, 5] => true  # as they are in direct line aka one is ancestor of the other one
```

Test your solution.

## Task 3 - REST with Spring

Please implement a **Spring Boot** and **Spring Framework based** REST service that provides Task 1 and Task 2 via an API. Thus, your solution shall accept an input graph and provide the result for Task 1 and Task 2 via API. For Task 2 it shall accept user input (for the node pair).
Test your solution.

### Clarifications

* The final version of your service must accept a graph as input and store it
(in memory is ok).
* The calculation results shall be available on request. Thus, on a second request.
* API documentation is mandatory (and shall be available without building the application)
* Think about the state and concurrent access

## SOLUTIONS:
## Task 1 - The Algorithm

### What the map holds, and why only one

There is a single `HashMap<Integer, Integer>`. Every individual that appears anywhere in the
input becomes a key, and the value is the number of parents recorded for that individual.

The obvious alternative is a map for the counts plus a set for "everyone I have seen". I did not
do that, because the set would be redundant. As soon as `putIfAbsent(parent, 0)` runs, the parent
exists as a key whether or not it ever shows up as a child, so the key set of the map already is
the set of all individuals. The values then answer the question that was actually asked. A second
structure would mean two lookups per pair instead of one, a second allocation, and one more thing
that can fall out of sync. A count of 0 carries the meaning "this person exists and has no
recorded parent" on its own.

The whole thing is two lines:

```java
countParents.putIfAbsent(parent, 0);      // register the parent without touching an existing count
countParents.merge(child, 1, Integer::sum);
```

Order of the input does not matter. If a node shows up as a child first, `merge` sets its count,
and a later `putIfAbsent` for that same node in a parent position leaves the count alone.

### Why no adjacency structure

Task 1 never asks who somebody's parent is. It only asks how many there are. A
`Map<Integer, List<Integer>>` would store every edge I do not need, cost noticeably more memory,
and I would still have to walk it to produce the counts. So I count while reading and never build
the graph.

This is scoping, not shortcutting. Task 2 does need real traversal and does build a child to
parents map. Task 1 does not, so it does not pay for one.

It also explains something you will notice reading the code: there is no special handling for
disconnected components, and none for generation depth. Nothing traverses, so neither case exists
as a case. The spec calls both out, and the answer to both is that they fall out for free.

### Complexity

Time is O(n) for n pairs. One pass to count, one pass over the map entries. The map holds at most
2n keys, so the second pass is O(n) as well. Space is O(v) for v distinct individuals, which is
bounded by 2n.

### Tests

`AncestryAnalyzerTest`, nine cases:

- `sampleGraph` - the exact graph from the task description, checked against the exact expected
  output. The baseline.
- `emptyInput` - zero pairs gives two empty sets rather than a crash.
- `disconnectedGraph` - four separate fragments in one input, confirming components do not
  interfere with each other.
- `twoParentsExcluded` - a node with both parents known appears in neither set. This is the case
  the `default` branch exists for.
- `nonContiguousIds` - negative IDs, a sparse ID, and `Integer.MAX_VALUE`, confirming IDs are
  treated as map keys and never as array indices.
- `deepChain` - a 100,000 generation chain. Only the root has no parent, and the number of one
  parent nodes matches the chain length. Depth is not a special case.
- `maximumSizedInput` - the full 1,000,000 pairs from the spec, confirming the limit is the
  limit and that the input is processed rather than refused.
- `resultIsImmutable` - both returned sets reject `add`, proving the `Set.copyOf` in the compact
  constructor does its job.
- `invalidInput` - a null array, a pair that is too short, a null pair, and a self parenting
  entry, each rejected with the expected exception type.

## Task 2 - Complex relationships

### Why there is an index now

Task 1 counted parents and never asked who they were, so it built nothing. Task 2 asks a
reachability question, and reachability needs edges. `RelationshipGraph` is that index, built once
from the pair list and then queried any number of times.

It maps child to parents, not parent to children. The question is about ancestors, so every walk
goes upward, and the map is oriented the way the walk runs. A parent to children map answers the
mirror question and would force a full scan to answer this one.

### What a node's parents are stored in

`Map<Integer, int[]>`, not `Map<Integer, List<Integer>>`. The spec caps a node at two parents, so
the value is an array of length 0, 1 or 2. An `ArrayList` for at most two boxed ints is a wrapper
object, a backing array with slack, and a size field, per node. The `Arrays.copyOf` when the second
parent arrives looks wasteful and is not: it happens at most once per node, because there is no
third parent to grow into.

Every root shares one `NO_PARENTS` instance. It is only ever read, never handed out to be written
to, so one static empty array covers every root at zero allocation.

Parents are registered as keys with `parents.putIfAbsent(parent, NO_PARENTS)`, the same move Task 1
makes with a count of 0. That is what makes the key set the set of all individuals, so `contains` is
a single lookup, `individuals` is the key set, and `parentsOf` on a root returns empty without a
null check anywhere in the traversal.

### The spec's reading of "common ancestor"

`[6, 5] => true`, annotated "as they are in direct line aka one is ancestor of the other one". So an
individual counts as part of its own line, and the comparison is between two inclusive lineages
rather than two strict ancestor sets. A node against itself is true on the same reading.

`[6, 5]` alone does not pin this down, because 6 and 5 also meet at 4. `directLineageWithoutCommonAncestor`
uses `{{1, 2}}`, where 1 is the parent of 2 and nothing sits above either: strict says false,
inclusive says true. That test is what fixes the interpretation.

The other direction is `[3, 8] => false` and `coParentsAreNotRelated`. 10 and 2 are both parents of
3, and sharing a child is not sharing an ancestor. Edges are only ever followed upward, so a common
descendant is invisible to the walk. There is no code guarding that case; it falls out.

### One set, one walk

`shareCommonAncestor` materializes the full lineage of `first`, then walks up from `second` breadth
first and returns on the first node that is already in that set.

Building both sets and intersecting them would be symmetric and obvious, and would also always pay
for the whole of both. Materializing one side and streaming the other lets the second walk stop at
the first hit, which for close relatives is a handful of nodes out of an arbitrarily deep graph. The
result is still symmetric, because intersection is, and `symmetry` asserts that over every ordered
pair in the sample graph instead of trusting the argument.

Both walks are iterative over an `ArrayDeque`. Recursion is shorter and dies on the 100,000
generation chain Task 1's tests already build.

### The visited set is not only for speed

The spec promises no cycles, and promises no node reachable twice by different paths from one
descendant. The `visited.add(parent)` guard, and `lineage.add(parent)` doing the same job in
`lineageOf`, mean neither promise is load bearing. A diamond is visited once instead of twice, and a
cycle terminates instead of hanging. Correctness does not rest on input the code cannot check.

### Complexity

Building the index is O(n) for n pairs. A query is O(a1 + a2), the sizes of the two lineages, each
bounded by v distinct individuals; every node has at most two parents, so edges are bounded by 2v.
Worst case per query is O(v), with early exit usually well under that. Space is O(v) for the index,
plus O(v) for the sets a query holds while running.

The `int[][]` overload rebuilds the index on every call, so it costs O(n) per query rather than
O(v). It exists so a raw pair list is callable directly, and its Javadoc says to prefer the stored
graph. Task 3 builds the index once per submitted graph, which is what it is for.

### Tests

`CommonAncestorTest`, thirteen cases:

- `specificationExamples` - the four pairs from the task description, exact expected results. The
  baseline.
- `directLineageWithoutCommonAncestor` - `{{1, 2}}`, the smallest graph where the inclusive and
  strict readings disagree. Pins down what the spec only annotates.
- `unrelatedRoots` - 10 and 4, two roots of the same graph with nothing above either.
- `coParentsAreNotRelated` - 10 and 2 share the child 3 and nothing else. Confirms the walk never
  goes downward.
- `siblings` - 6 and 17 both have 5 as a parent. The shortest true case that is not a direct line.
- `distantRelatives` - 9 and 17 meet at 4, two levels up on both sides.
- `sameIndividual` - a node against itself, once at a leaf and once at a root.
- `disconnectedComponents` - `{{1, 2}, {3, 4}}`, two individuals whose walks never touch.
- `symmetry` - every ordered pair in the sample graph, asserting the answer does not depend on which
  argument is which. The implementation treats the two arguments differently, so this is asserted
  rather than assumed.
- `unknownIndividual` - an ID absent from the graph, in either position, rejected rather than
  silently returning false. Not knowing someone is not evidence they are unrelated.
- `rawPairOverload` - the convenience overload agrees with the indexed one.
- `invalidInput` - `RelationshipGraph.of` rejects the same four malformed inputs Task 1 rejects.
- `graphContainsEveryone` - the individual count, plus `contains` for a node that only ever appears
  as a parent, one that only appears as a child, and one that does not appear at all.

## Task 3 - Implementation of REST APIs

## REST with Spring

### Build and run

```
./build.sh    # mvn clean verify, compiles and runs every test
./start.sh    # java -jar target/ancestry-service.jar, serves on :8080
```

Java 25 and Maven. The enforcer plugin fails the build on an older JDK rather than letting it fail
later with a confusing class file version error. Spring Boot 4.1.0, which is why the web starter is
`spring-boot-starter-webmvc` and not `spring-boot-starter-web`.

```
POST   /api/graphs                     submit and store a graph, returns an id
GET    /api/graphs/{id}                the stored graph
GET    /api/graphs/{id}/parentage      Task 1
GET    /api/graphs/{id}/common-ancestor?first=6&second=8   Task 2
DELETE /api/graphs/{id}                release it
```

```bash
curl -sS -X POST localhost:8080/api/graphs -H 'Content-Type: application/json' \
  -d '{"pairs": [[10,3],[2,3],[3,6],[5,6],[5,17],[4,5],[4,8],[8,9]]}'
# {"id":"3f2b1c0e-...","pairCount":8,"individualCount":9,"submittedAt":"..."}

curl -sS localhost:8080/api/graphs/3f2b1c0e-.../parentage
# {"zeroParent":[2,4,10],"oneParent":[5,8,9,17]}

curl -sS 'localhost:8080/api/graphs/3f2b1c0e-.../common-ancestor?first=6&second=8'
# {"first":6,"second":8,"shareCommonAncestor":true}
```

### API documentation

`src/main/resources/static/openapi.yaml`, hand written and committed. The spec asks for
documentation available without building the application, so it is a file you can open in the repo
right now. A springdoc generated spec would only exist once the service compiles and runs, which is
the one condition the requirement rules out. It is also served at `/openapi.yaml` by the running
service, and renders in https://editor.swagger.io if you want it as a page.

The cost is that it can drift from the code. `GraphApiTest` is what keeps it honest: every status
code and field name in the spec is asserted there.

### The graph is the resource

The spec asks for the results on a second request, which is a resource shape, not an endpoint shape.
`POST /api/graphs` takes the data and gives back an id; everything else is a GET against that id.

That falls out well. Both questions become safe, idempotent and cacheable, and a caller asks either
of them any number of times without resending a graph that may be 1,000,000 pairs long. An endpoint
that took the graph and the pair together and answered in one shot would have to resend the whole
graph per question, and would have nowhere to put the Task 1 result.

The id is a random UUID rather than a counter, so one caller cannot reach another caller's graph by
guessing the next number.

### What is computed when

Submitting builds the index and stops. Nothing is analyzed.

Task 1 is computed on the first request for it and kept. Doing it on submit instead would make every
POST pay for a result that may never be asked for, and the spec explicitly wants the answer on the
second request, not the first.

Task 2 cannot be precomputed the same way. The pair is user input at query time and there are
O(v^2) of them, so it runs per request against the stored index.

This is where Task 1's decision not to build an adjacency structure gets its second look. The
service already has an index, because Task 2 needs one. So `AncestryAnalyzer` gains an
`analyze(RelationshipGraph)` overload and Task 1's answer is derived from the same index, in O(v)
over individuals rather than O(n) over pairs. `analyze(int[][])` is untouched and still the answer to
Task 1 as asked: given a pair list and nothing else, do not build a graph you were not asked for.
The alternative was for `GraphContainer` to hold the raw `int[][]` alongside the index purely to have
something to hand to the existing method, which is a copy of the input kept alive for the life of the
graph so that a method signature does not have to change.

### State and concurrent access

The store is a `ConcurrentHashMap` rather than a synchronized map, because the traffic is read
heavy: a graph is submitted once and then read by an unbounded number of requests. Readers do not
block each other.

`RelationshipGraph` is immutable, which is what makes the rest of it easy. Every request reads the
index and none writes to it, so concurrent Task 2 queries against one graph need no lock at all.
`AncestryAnalyzer` is stateless, so a singleton bean is safe and concurrent requests cannot interfere
through it. Neither of those is luck; both were built that way in Tasks 1 and 2 and this is where it
pays.

The one piece of mutable state is the memoized Task 1 result, and it uses double checked locking on
a volatile field. Volatile so a reader taking the fast path cannot see a half published result. Not
a plain compare and set, because that lets several threads all compute and all but one throw their
answer away, which is harmless for a pure function and expensive when the function is a pass over a
million pairs. The lock is on the individual `GraphContainer`, so a slow analysis of one graph never
blocks a request about another.

Capacity is a counter, not `graphs.size()`. Size on a concurrent map is an estimate, and checking it
before putting is check then act: several submissions could each see room and all take it. The
counter reserves a slot first and gives it back if the reservation was over the limit, so the bound
holds however many threads submit at once. `GraphStoreTest.capacityIsNotRacy` is the test that would
fail on the size version.

### Errors

The algorithm does not know it is behind HTTP and does not gain an opinion about status codes. It
reports a bad argument the way Java reports a bad argument, and `ApiExceptionManager` maps it once.
Responses are RFC 9457 problem details, matching what Spring already emits for an unreadable body or
a missing query parameter, so a client parses one error shape.

An unknown individual is 400, not 404. The graph is the resource and it exists; the query parameter
is what is wrong for it. It is not a `false` either, for the reason Task 2 gives: not knowing someone
is not evidence they are unrelated.

`NullPointerException` is deliberately not mapped to 400. The only null the algorithm guards against
is a null pair list, and `GraphRequest` rejects that first with bean validation, so an NPE reaching
the handler would be a bug and should read as a 500.

`GraphRequest` validates presence and nothing else. What counts as a valid graph is decided once, by
`InputValidation` behind `RelationshipGraph.of`, so the API cannot drift into accepting something the
algorithm rejects. `GraphApiTest.invalidGraph` sends the same four malformed inputs Task 1 and Task 2
reject and expects 400 for each.

### Known limits

Graphs live in memory and are lost on restart. In memory is what the spec allows.

The store is bounded by `ancestry.store.capacity`, default 100, and only ever shrinks on DELETE.
There is no TTL. A 1,000,000 pair graph is a large object and an unbounded map of them is a leak
with a plausible looking accessor, so there is a limit; the limit is a config value to be lowered
rather than discovered in an OOM. A real service would evict on idle time instead, which is a cache
policy and a dependency this test does not need.

### Tests

`GraphApiTest`, the API end to end over the real algorithm rather than a mock of it. Task 1 and Task
2 are already unit tested; what is untested until here is the wiring, the status codes and the JSON.
Bodies are raw strings, not serialized from objects, so the assertions are against the JSON a client
actually writes.

- `parentage`, `commonAncestor` - the specification's expected output for both tasks, through HTTP.
- `parentageIsRepeatable` - the second request answers the same as the first.
- `describe`, `emptyGraph`, `discard` - the resource lifecycle, including that an empty graph is
  stored and answered rather than refused.
- `unknownGraph` - 404 on every endpoint, including one that would otherwise reach the algorithm.
- `unknownIndividual`, `missingParameter`, `invalidGraph` - 400, with the problem detail body.

`GraphContainerTest`:

- `parentageIsMemoized` - `assertSame`, not `assertEquals`. Two equal results would mean the work
  was done twice.
- `parentageIsComputedOnceUnderContention` - 32 threads released together onto an uncomputed graph
  all receive the same instance.
- `commonAncestorIsAnsweredConcurrently` - 64 concurrent Task 2 queries against one graph.
- `unknownIndividual` - rejected at this layer, not just at the controller.

`GraphStoreTest`:

- `storeAndGet`, `unknownId`, `discard` - the store contract, including that discarding frees the
  slot as well as the id.
- `concurrentSubmissions` - 200 submissions across 16 threads produce 200 distinct retrievable ids.
- `capacityIsNotRacy` - 100 threads against a capacity of 10 accept exactly 10.
## Resources

[^1]: https://git-scm.com
[^2]: support@fyltura.de
[^3]: https://expertsieve.freshdesk.com/