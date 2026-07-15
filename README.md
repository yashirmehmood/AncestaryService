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

## Resources

[^1]: https://git-scm.com
[^2]: support@fyltura.de
[^3]: https://expertsieve.freshdesk.com/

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