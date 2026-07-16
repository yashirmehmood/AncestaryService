package de.fyltura.ancestryservice.api;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;


@SpringBootTest
@AutoConfigureMockMvc
class GraphApiTest {

    private static final String SAMPLE_GRAPH = """
            {"pairs": [[10, 3], [2, 3], [3, 6], [5, 6], [5, 17], [4, 5], [4, 8], [8, 9]]}
            """;

    @Autowired
    private MockMvc mvc;

    private String submitSampleGraph() throws Exception {
        String location = mvc.perform(post("/api/graphs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SAMPLE_GRAPH))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.pairCount").value(8))
                .andExpect(jsonPath("$.individualCount").value(9))
                .andReturn()
                .getResponse()
                .getHeader("Location");

        return location.substring(location.lastIndexOf('/') + 1);
    }

    @Test
    @DisplayName("Task 1 is answered on a second request, from the stored graph")
    void parentage() throws Exception {
        String id = submitSampleGraph();

        mvc.perform(get("/api/graphs/{id}/parentage", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zeroParent", containsInAnyOrder(10, 2, 4)))
                .andExpect(jsonPath("$.oneParent", containsInAnyOrder(5, 17, 8, 9)));
    }

    @Test
    @DisplayName("Task 1 gives the same answer when asked twice")
    void parentageIsRepeatable() throws Exception {
        String id = submitSampleGraph();

        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(get("/api/graphs/{id}/parentage", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.zeroParent", containsInAnyOrder(10, 2, 4)));
        }
    }

    @Test
    @DisplayName("Task 2 answers the four examples from the specification")
    void commonAncestor() throws Exception {
        String id = submitSampleGraph();

        assertCommonAncestor(id, 3, 8, false);
        assertCommonAncestor(id, 5, 8, true);
        assertCommonAncestor(id, 6, 8, true);
        assertCommonAncestor(id, 6, 5, true);
    }

    private void assertCommonAncestor(String id, int first, int second, boolean expected) throws Exception {
        mvc.perform(get("/api/graphs/{id}/common-ancestor", id)
                        .param("first", String.valueOf(first))
                        .param("second", String.valueOf(second)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.first").value(first))
                .andExpect(jsonPath("$.second").value(second))
                .andExpect(jsonPath("$.shareCommonAncestor").value(expected));
    }

    @Test
    @DisplayName("a graph is described by the id it was stored under")
    void describe() throws Exception {
        String id = submitSampleGraph();

        mvc.perform(get("/api/graphs/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.individualCount").value(9));
    }

    @Test
    @DisplayName("an empty graph is stored and answered rather than refused")
    void emptyGraph() throws Exception {
        String location = mvc.perform(post("/api/graphs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pairs\": []}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.individualCount").value(0))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location + "/parentage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zeroParent").isEmpty())
                .andExpect(jsonPath("$.oneParent").isEmpty());
    }

    @Test
    @DisplayName("a discarded graph is gone")
    void discard() throws Exception {
        String id = submitSampleGraph();

        mvc.perform(delete("/api/graphs/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/graphs/{id}/parentage", id)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/graphs/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("an unknown graph id is 404 on every endpoint")
    void unknownGraph() throws Exception {
        mvc.perform(get("/api/graphs/{id}", "not-an-id")).andExpect(status().isNotFound());
        mvc.perform(get("/api/graphs/{id}/parentage", "not-an-id")).andExpect(status().isNotFound());
        mvc.perform(get("/api/graphs/{id}/common-ancestor", "not-an-id")
                        .param("first", "6").param("second", "8"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("an individual outside the graph is 400, not a false answer")
    void unknownIndividual() throws Exception {
        String id = submitSampleGraph();

        mvc.perform(get("/api/graphs/{id}/common-ancestor", id)
                        .param("first", "999").param("second", "8"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid input"))
                .andExpect(jsonPath("$.detail").value("individual 999 is not in the graph"));
    }

    @Test
    @DisplayName("a missing individual parameter is 400")
    void missingParameter() throws Exception {
        String id = submitSampleGraph();

        mvc.perform(get("/api/graphs/{id}/common-ancestor", id).param("first", "6"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("the API rejects exactly what the algorithm rejects")
    void invalidGraph() throws Exception {
        assertRejected("{\"pairs\": [[1]]}");            // pair too short
        assertRejected("{\"pairs\": [null]}");           // null pair
        assertRejected("{\"pairs\": [[1, 1]]}");         // self parenting
        assertRejected("{\"pairs\": null}");             // pairs missing
        assertRejected("{}");                            // body without pairs
        assertRejected("{\"pairs\": [[\"a\", 3]]}");     // id is not an int
        assertRejected("not json");
    }

    private void assertRejected(String body) throws Exception {
        mvc.perform(post("/api/graphs").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }
}