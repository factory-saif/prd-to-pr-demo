package com.example.facilities.workorder.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.facilities.workorder.MutableClock;
import com.jayway.jsonpath.JsonPath;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;

@SpringBootTest(properties = "facilities.demo-data=false")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class WorkOrderDetailsApiTest {

    private static final Instant START = Instant.parse("2026-03-02T09:00:00Z");

    @TestConfiguration
    static class AdvancingClock {
        @Bean
        @Primary
        MutableClock mutableClock() {
            return new MutableClock(START);
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MutableClock clock;

    @Test
    void editedLocationIsReturnedAndSearchable() throws Exception {
        String id = createAndStart();

        mvc.perform(edit(id, "{\"location\":\"Room 204\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.location").value("Room 204"))
                .andExpect(jsonPath("$.title").value("Leak near server racks"))
                .andExpect(jsonPath("$.description").value("Dripping from ceiling"))
                .andExpect(jsonPath("$.category").value("PLUMBING"));

        mvc.perform(get("/api/work-orders").param("q", "Room 204"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));
    }

    @Test
    void categoryChangeMovesFilterResults() throws Exception {
        String id = create();

        mvc.perform(edit(id, "{\"category\":\"ELECTRICAL\"}")).andExpect(status().isOk());

        mvc.perform(get("/api/work-orders").param("category", "ELECTRICAL"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/api/work-orders").param("category", "PLUMBING"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void editLeavesWorkflowFieldsUnchanged() throws Exception {
        String id = createAndStart();
        clock.advance(Duration.ofHours(60));
        Map<String, Object> before = order(id);

        mvc.perform(edit(id, "{\"title\":\"Leak in rack row 3\",\"category\":\"GENERAL\"}"))
                .andExpect(status().isOk());

        Map<String, Object> after = order(id);
        for (String field : List.of("status", "priority", "assignee", "requester", "dueAt", "overdue", "atRisk")) {
            assertThat(after.get(field)).as(field).isEqualTo(before.get(field));
        }
        assertThat(after.get("atRisk")).isEqualTo(true);
    }

    @Test
    void editAddsOneActivityEntryListingOnlyChangedFields() throws Exception {
        String id = create();
        List<Map<String, Object>> before = activity(id);
        clock.advance(Duration.ofHours(2));

        mvc.perform(edit(id, """
                        {"title":"Leak near server racks","location":" Room 204 ","description":"New text",
                         "category":"PLUMBING"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.updatedAt").value("2026-03-02T11:00:00Z"));

        List<Map<String, Object>> after = activity(id);
        assertThat(after).hasSize(before.size() + 1);
        Map<String, Object> last = after.get(after.size() - 1);
        assertThat(last.get("at")).isEqualTo("2026-03-02T11:00:00Z");
        assertThat(last.get("message")).isEqualTo("Details updated: location, description");
    }

    @Test
    void invalidValuesReturn400WithFieldErrors() throws Exception {
        String id = create();
        int before = activity(id).size();

        Map<String, String> cases = Map.of(
                "{\"title\":\"   \"}", "title",
                "{\"title\":\"\"}", "title",
                "{\"location\":\"  \"}", "location",
                "{\"title\":\"" + "x".repeat(121) + "\"}", "title",
                "{\"location\":\"" + "x".repeat(121) + "\"}", "location",
                "{\"description\":\"" + "x".repeat(2001) + "\"}", "description",
                "{\"category\":\"PLUMBERY\"}", "category");
        for (Map.Entry<String, String> c : cases.entrySet()) {
            mvc.perform(edit(id, c.getKey()))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors." + c.getValue()).exists());
        }
        assertThat(activity(id)).hasSize(before);
    }

    @Test
    void emptyAndNoOpBodiesReturn409() throws Exception {
        String id = create();
        int before = activity(id).size();

        for (String body : List.of("{}", "{\"title\":\"Leak near server racks\",\"category\":\"PLUMBING\"}",
                "{\"location\":\" Tower A · Floor 3 \"}")) {
            mvc.perform(edit(id, body)).andExpect(status().isConflict());
        }
        assertThat(activity(id)).hasSize(before);
    }

    @Test
    void descriptionsThatTrimToEmptyAreNoOpsWhenAlreadyCleared() throws Exception {
        String id = create();
        mvc.perform(edit(id, "{\"description\":\"\"}")).andExpect(status().isOk());
        clock.advance(Duration.ofHours(1));
        Map<String, Object> before = order(id);
        assertThat(before.get("description")).isNull();

        for (String value : List.of("\\u0000", " \\u0000 ", "\\u0000\\u2003\\u0000", "\\u2003", "   ")) {
            mvc.perform(edit(id, "{\"description\":\"" + value + "\"}"))
                    .andExpect(status().isConflict());
        }

        Map<String, Object> after = order(id);
        assertThat(after.get("description")).isNull();
        assertThat(after.get("updatedAt")).isEqualTo(before.get("updatedAt"));
        assertThat(after.get("activity")).isEqualTo(before.get("activity"));
    }

    @Test
    void descriptionsThatTrimToEmptyClearANonemptyDescriptionOnce() throws Exception {
        for (String value : List.of("\\u0000", "\\u2003")) {
            String id = create();
            int before = activity(id).size();

            mvc.perform(edit(id, "{\"description\":\"" + value + "\"}")).andExpect(status().isOk());

            assertThat(order(id).get("description")).as(value).isNull();
            List<Map<String, Object>> after = activity(id);
            assertThat(after).as(value).hasSize(before + 1);
            assertThat(after.get(after.size() - 1).get("message")).isEqualTo("Details updated: description");
            mvc.perform(edit(id, "{\"description\":\"" + value + "\"}")).andExpect(status().isConflict());
            assertThat(activity(id)).as(value).hasSize(before + 1);
        }
    }

    @Test
    void closedOrdersReturn409AndUnknownIdReturns404() throws Exception {
        String completed = createAndStart();
        mvc.perform(statusChange(completed, "COMPLETED")).andExpect(status().isOk());
        String cancelled = create();
        mvc.perform(statusChange(cancelled, "CANCELLED")).andExpect(status().isOk());

        for (String id : List.of(completed, cancelled)) {
            mvc.perform(edit(id, "{\"location\":\"Room 204\"}")).andExpect(status().isConflict());
            mvc.perform(get("/api/work-orders/{id}", id))
                    .andExpect(jsonPath("$.location").value("Tower A · Floor 3"));
        }
        mvc.perform(edit("WO-9999", "{\"location\":\"Room 204\"}")).andExpect(status().isNotFound());
    }

    @Test
    void unicodeAndControlWhitespaceTitlesAndLocationsReturn400() throws Exception {
        String id = create();
        int before = activity(id).size();

        for (String field : List.of("title", "location")) {
            for (String value : List.of("\\u001f", "\\u2003", " \\u001f\\u2003 ")) {
                mvc.perform(edit(id, "{\"" + field + "\":\"" + value + "\"}"))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.errors." + field).exists());
            }
        }
        mvc.perform(edit(id, "{\"title\":\" Fuite près des baies \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Fuite près des baies"));
        assertThat(activity(id)).hasSize(before + 1);
    }

    @Test
    void numericAndWrongTypeCategoriesReturn400WithFieldError() throws Exception {
        String id = create();
        int before = activity(id).size();

        for (String category : List.of("0", "\"0\"", "3", "true", "{}", "[\"HVAC\"]")) {
            mvc.perform(edit(id, "{\"category\":" + category + "}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors.category").exists());
        }
        mvc.perform(get("/api/work-orders/{id}", id)).andExpect(jsonPath("$.category").value("PLUMBING"));
        assertThat(activity(id)).hasSize(before);

        mvc.perform(edit(id, "not json")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    private String createAndStart() throws Exception {
        String id = create();
        mvc.perform(post("/api/work-orders/{id}/assign", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"assignee\":\"Priya Shah\"}")).andExpect(status().isOk());
        mvc.perform(statusChange(id, "IN_PROGRESS")).andExpect(status().isOk());
        return id;
    }

    private String create() throws Exception {
        String response = mvc.perform(post("/api/work-orders").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Leak near server racks","location":"Tower A · Floor 3",
                                 "description":"Dripping from ceiling",
                                 "category":"PLUMBING","priority":"MEDIUM","requester":"Casey Nguyen"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private Map<String, Object> order(String id) throws Exception {
        return JsonPath.read(mvc.perform(get("/api/work-orders/{id}", id)).andReturn().getResponse()
                .getContentAsString(), "$");
    }

    private List<Map<String, Object>> activity(String id) throws Exception {
        return JsonPath.read(mvc.perform(get("/api/work-orders/{id}", id)).andReturn().getResponse()
                .getContentAsString(), "$.activity");
    }

    private static RequestBuilder edit(String id, String body) {
        return post("/api/work-orders/{id}/details", id).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static RequestBuilder statusChange(String id, String status) {
        return post("/api/work-orders/{id}/status", id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + status + "\"}");
    }
}
