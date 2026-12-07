package com.example.facilities.workorder.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.facilities.workorder.MutableClock;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@SpringBootTest(properties = "facilities.demo-data=false")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class WorkOrderCsvExportApiTest {

    /** A Monday. Seeded orders are created between here and {@link #NOW}. */
    private static final Instant START = Instant.parse("2026-03-02T09:00:00Z");

    /**
     * 14:30 on the same day: the Urgent order created at 09:00 is overdue (due 13:00), and the Urgent
     * order created at 11:00 is at risk (from 14:00, due 15:00).
     */
    private static final Instant NOW = Instant.parse("2026-03-02T14:30:00Z");

    private static final String EXPORT = "/api/work-orders/export.csv";
    private static final String LIST = "/api/work-orders";
    private static final String HEADER =
            "ID,Title,Location,Category,Priority,Status,Assignee,Requester,Created at,Due at,Overdue";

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

    @Autowired
    private ObjectMapper json;

    private String openHigh;
    private String openHighPlumbing;
    private String assignedMedium;
    private String inProgressLow;
    private String completedHigh;
    private String urgentOverdue;
    private String urgentAtRisk;

    @BeforeEach
    void seed() throws Exception {
        urgentOverdue = create("Breaker tripped on 4", "Tower B · Floor 4", "ELECTRICAL", "URGENT", "Lee Park");
        openHigh = create("Thermostat dead", "Tower A · Floor 2", "HVAC", "HIGH", "Casey Nguyen");
        openHighPlumbing = create("Leak near server racks", "Tower A · Floor 3", "PLUMBING", "HIGH",
                "Casey Nguyen");
        assignedMedium = create("Badge reader offline", "Lobby", "SECURITY", "MEDIUM", "Jordan Lee");
        assign(assignedMedium, "Priya Shah");
        inProgressLow = create("Restock paper towels", "Tower A · Floor 1", "CLEANING", "LOW", "Jordan Lee");
        assign(inProgressLow, "Sam Rivera");
        changeStatus(inProgressLow, "IN_PROGRESS");
        completedHigh = create("Replace ceiling tile", "Tower B · Floor 2", "GENERAL", "HIGH", "Lee Park");
        assign(completedHigh, "Sam Rivera");
        changeStatus(completedHigh, "IN_PROGRESS");
        changeStatus(completedHigh, "COMPLETED");
        clock.advance(Duration.ofHours(2));
        urgentAtRisk = create("No hot water", "Tower B · Floor 1", "PLUMBING", "URGENT", "Casey Nguyen");
        clock.advance(Duration.between(START.plus(Duration.ofHours(2)), NOW));

        mvc.perform(get("/api/work-orders/{id}", urgentOverdue)).andExpect(jsonPath("$.overdue").value(true));
        mvc.perform(get("/api/work-orders/{id}", urgentAtRisk)).andExpect(jsonPath("$.atRisk").value(true));
    }

    @Test
    void exportIsACsvAttachmentNamedForTodayInUtc() throws Exception {
        mvc.perform(get(EXPORT))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"work-orders-2026-03-02.csv\""));

        clock.advance(Duration.between(NOW, Instant.parse("2026-03-03T00:00:00Z")));
        mvc.perform(get(EXPORT))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"work-orders-2026-03-03.csv\""));
    }

    @Test
    void bodyIsUtf8WithoutAByteOrderMark() throws Exception {
        byte[] body = mvc.perform(get(EXPORT)).andReturn().getResponse().getContentAsByteArray();

        assertThat(body[0]).isEqualTo((byte) 'I');
        assertThat(new String(body, StandardCharsets.UTF_8)).contains("Tower A · Floor 3");
    }

    @Test
    void headerRowComesFirstAndRecordsMatchTheListInOrder() throws Exception {
        String csv = exportBody();

        assertThat(csv).startsWith(HEADER + "\r\n").endsWith("\r\n");
        List<List<String>> records = CsvTestReader.read(csv);
        assertThat(records.get(0)).containsExactly(HEADER.split(","));
        assertThat(records).allSatisfy(record -> assertThat(record).hasSize(11));
        assertThat(ids(records)).hasSize(7).containsExactlyElementsOf(listIds());
    }

    @Test
    void eachFilterAndCombinationExportsTheSameIdsAsTheList() throws Exception {
        List<String[]> queries = List.of(
                new String[] {},
                new String[] {"status", "OPEN"},
                new String[] {"status", "ASSIGNED"},
                new String[] {"status", "IN_PROGRESS"},
                new String[] {"status", "COMPLETED"},
                new String[] {"priority", "HIGH"},
                new String[] {"priority", "URGENT"},
                new String[] {"category", "PLUMBING"},
                new String[] {"category", "HVAC"},
                new String[] {"overdue", "true"},
                new String[] {"overdue", "false"},
                new String[] {"atRisk", "true"},
                new String[] {"atRisk", "false"},
                new String[] {"q", "tower a"},
                new String[] {"q", "Priya"},
                new String[] {"q", urgentAtRisk},
                new String[] {"status", "OPEN", "priority", "HIGH"},
                new String[] {"category", "PLUMBING", "priority", "URGENT", "atRisk", "true"},
                new String[] {"priority", "HIGH", "q", "casey"},
                new String[] {"overdue", "false", "atRisk", "false", "status", "OPEN"});

        for (String[] query : queries) {
            List<String> expected = listIds(query);
            assertThat(ids(CsvTestReader.read(exportBody(query))))
                    .as(String.join("&", query))
                    .containsExactlyElementsOf(expected);
        }
        assertThat(listIds("status", "OPEN", "priority", "HIGH")).containsExactly(openHigh, openHighPlumbing);
        assertThat(listIds("overdue", "true")).containsExactly(urgentOverdue);
        assertThat(listIds("atRisk", "true")).containsExactly(urgentAtRisk);
    }

    @Test
    void filterValuesTheListAcceptsOrRejectsBehaveTheSameOnExport() throws Exception {
        List<String[]> queries = List.of(
                new String[] {"status", ""},
                new String[] {"status", "  OPEN  "},
                new String[] {"overdue", "1"},
                new String[] {"overdue", "no"},
                new String[] {"q", ""},
                new String[] {"q", "   "},
                new String[] {"q", "\u00a0Tower"},
                new String[] {"q", "lea\u0000k"},
                new String[] {"status", "NOPE"},
                new String[] {"status", "open"},
                new String[] {"status", "0"},
                new String[] {"status", "\u00a0OPEN"},
                new String[] {"status", "OPEN\u200b"},
                new String[] {"status", "OPEN\u0000"},
                new String[] {"status", "OPEN", "status", "COMPLETED"},
                new String[] {"priority", "SOON"},
                new String[] {"priority", "3"},
                new String[] {"category", "hvac"},
                new String[] {"overdue", "maybe"},
                new String[] {"overdue", "\u00a0true"},
                new String[] {"atRisk", "2"},
                new String[] {"atRisk", "null"});

        for (String[] query : queries) {
            String label = String.join("&", query);
            MockHttpServletResponse list = mvc.perform(withParams(get(LIST), query)).andReturn().getResponse();
            MockHttpServletResponse export = mvc.perform(withParams(get(EXPORT), query)).andReturn().getResponse();

            assertThat(export.getStatus()).as(label).isEqualTo(list.getStatus());
            if (list.getStatus() == 200) {
                List<String> listIds = JsonPath.read(list.getContentAsString(), "$[*].id");
                assertThat(ids(CsvTestReader.read(export.getContentAsString(StandardCharsets.UTF_8))))
                        .as(label).containsExactlyElementsOf(listIds);
            } else {
                assertThat(export.getStatus()).as(label).isEqualTo(400);
                assertThat(export.getContentType()).as(label).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
                assertThat(problemWithoutInstance(export)).as(label).isEqualTo(problemWithoutInstance(list));
            }
        }
    }

    @Test
    void filterThatMatchesNothingReturnsOnlyTheHeaderRow() throws Exception {
        mvc.perform(get(EXPORT).param("q", "no such order"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8"));

        assertThat(exportBody("q", "no such order")).isEqualTo(HEADER + "\r\n");
        assertThat(exportBody("status", "CANCELLED")).isEqualTo(HEADER + "\r\n");
        assertThat(exportBody("status", "COMPLETED", "overdue", "true")).isEqualTo(HEADER + "\r\n");
    }

    @Test
    void invalidFilterValuesReturnTheListsProblemDetails() throws Exception {
        for (String[] query : List.of(new String[] {"status", "NOPE"}, new String[] {"overdue", "maybe"})) {
            String parameter = query[0];
            MockHttpServletResponse list = mvc.perform(withParams(get(LIST), query))
                    .andExpect(status().isBadRequest())
                    .andReturn().getResponse();

            MockHttpServletResponse export = mvc.perform(withParams(get(EXPORT), query))
                    .andExpect(status().isBadRequest())
                    .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.title").value("Malformed request"))
                    .andExpect(jsonPath("$.detail").value("Unsupported value for parameter '" + parameter + "'"))
                    .andExpect(jsonPath("$.instance").value(EXPORT))
                    .andExpect(header().doesNotExist(HttpHeaders.CONTENT_DISPOSITION))
                    .andReturn().getResponse();

            assertThat(problemWithoutInstance(export)).isEqualTo(problemWithoutInstance(list));
        }
    }

    @Test
    void invalidFilterStaysJsonWhenTheClientOnlyAcceptsCsv() throws Exception {
        mvc.perform(get(EXPORT).param("status", "NOPE").accept("text/csv"))
                .andExpect(status().isBadRequest())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.title").value("Malformed request"))
                .andExpect(jsonPath("$.detail").value("Unsupported value for parameter 'status'"));
    }

    @Test
    void cellsUseEnumCodesIsoTimestampsAndTheListsOverdueFlag() throws Exception {
        List<Map<String, Object>> list = JsonPath.read(listBody(), "$");
        List<List<String>> records = CsvTestReader.read(exportBody());
        assertThat(records).hasSize(list.size() + 1);

        for (int i = 0; i < list.size(); i++) {
            Map<String, Object> order = list.get(i);
            List<String> row = records.get(i + 1);
            assertThat(row).as((String) order.get("id")).containsExactly(
                    (String) order.get("id"),
                    (String) order.get("title"),
                    (String) order.get("location"),
                    (String) order.get("category"),
                    (String) order.get("priority"),
                    (String) order.get("status"),
                    order.get("assignee") == null ? "" : (String) order.get("assignee"),
                    (String) order.get("requester"),
                    (String) order.get("createdAt"),
                    (String) order.get("dueAt"),
                    String.valueOf(order.get("overdue")));
        }

        assertThat(row(records, inProgressLow)).containsExactly(inProgressLow, "Restock paper towels",
                "Tower A · Floor 1", "CLEANING", "LOW", "IN_PROGRESS", "Sam Rivera", "Jordan Lee",
                "2026-03-02T09:00:00Z", "2026-03-09T09:00:00Z", "false");
        assertThat(row(records, urgentOverdue)).containsExactly(urgentOverdue, "Breaker tripped on 4",
                "Tower B · Floor 4", "ELECTRICAL", "URGENT", "OPEN", "", "Lee Park",
                "2026-03-02T09:00:00Z", "2026-03-02T13:00:00Z", "true");
        assertThat(row(records, completedHigh).get(5)).isEqualTo("COMPLETED");
        assertThat(row(records, completedHigh).get(10)).isEqualTo("false");
        assertThat(exportBody()).contains("\r\n" + urgentOverdue + ",Breaker tripped on 4,Tower B · Floor 4,"
                + "ELECTRICAL,URGENT,OPEN,,Lee Park,2026-03-02T09:00:00Z,2026-03-02T13:00:00Z,true\r\n");
    }

    @Test
    void commasQuotesAndLineBreaksRoundTripAsOneCell() throws Exception {
        String title = "Leak, \"urgent\" at desk 4\nsecond line\r\nthird line";
        String location = "Tower A, Floor 3";
        String id = create(title, location, "PLUMBING", "LOW", "O\"Brien, Pat");

        String csv = exportBody("q", id);
        List<List<String>> records = CsvTestReader.read(csv);

        assertThat(records).hasSize(2);
        assertThat(records.get(1).subList(0, 3)).containsExactly(id, title, location);
        assertThat(records.get(1).get(7)).isEqualTo("O\"Brien, Pat");
        assertThat(csv).contains(",\"Leak, \"\"urgent\"\" at desk 4\nsecond line\r\nthird line\","
                + "\"Tower A, Floor 3\",");
        assertThat(csv).endsWith(",false\r\n");
    }

    @Test
    void formulaLikeValuesAreExportedAsText() throws Exception {
        String formula = create("=1+1", "+44 Annex", "GENERAL", "LOW", "@ops");
        assign(formula, "-Night shift");
        String hyperlink = create("=HYPERLINK(\"http://evil.example\",\"Open\")", "Lobby", "GENERAL", "LOW",
                "Jordan Lee");

        String csv = exportBody();
        List<List<String>> records = CsvTestReader.read(csv);

        assertThat(row(records, formula)).containsSubsequence("'=1+1", "'+44 Annex", "'-Night shift", "'@ops");
        assertThat(csv).contains(formula + ",'=1+1,'+44 Annex,GENERAL,LOW,ASSIGNED,'-Night shift,'@ops,");
        assertThat(row(records, hyperlink).get(1)).isEqualTo("'=HYPERLINK(\"http://evil.example\",\"Open\")");
        assertThat(csv).contains(hyperlink + ",\"'=HYPERLINK(\"\"http://evil.example\"\",\"\"Open\"\")\",Lobby,");
        mvc.perform(get("/api/work-orders/{id}", formula)).andExpect(jsonPath("$.title").value("=1+1"));
    }

    @Test
    void exportPathIsNeverTreatedAsAWorkOrderId() throws Exception {
        mvc.perform(get("/api/work-orders/{id}", openHigh))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(openHigh))
                .andExpect(jsonPath("$.title").value("Thermostat dead"));
        mvc.perform(get("/api/work-orders/{id}", "WO-9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Work order not found"));
        mvc.perform(get("/api/work-orders/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(7));

        for (MediaType accept : List.of(MediaType.ALL, MediaType.APPLICATION_JSON, MediaType.TEXT_HTML)) {
            MockHttpServletResponse response = mvc.perform(get(EXPORT).accept(accept))
                    .andReturn().getResponse();
            assertThat(response.getStatus()).as(accept.toString()).isEqualTo(200);
            assertThat(response.getContentType()).as(accept.toString()).isEqualTo("text/csv;charset=UTF-8");
            assertThat(response.getContentAsString(StandardCharsets.UTF_8)).startsWith(HEADER + "\r\n");
        }
    }

    private String create(String title, String location, String category, String priority, String requester)
            throws Exception {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("title", title);
        body.put("location", location);
        body.put("category", category);
        body.put("priority", priority);
        body.put("requester", requester);
        String response = mvc.perform(post(LIST).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private void assign(String id, String assignee) throws Exception {
        mvc.perform(post("/api/work-orders/{id}/assign", id).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("assignee", assignee))))
                .andExpect(status().isOk());
    }

    private void changeStatus(String id, String status) throws Exception {
        mvc.perform(post("/api/work-orders/{id}/status", id).contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsString(Map.of("status", status))))
                .andExpect(status().isOk());
    }

    private String exportBody(String... query) throws Exception {
        return mvc.perform(withParams(get(EXPORT), query))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private String listBody(String... query) throws Exception {
        return mvc.perform(withParams(get(LIST), query))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }

    private List<String> listIds(String... query) throws Exception {
        return JsonPath.read(listBody(query), "$[*].id");
    }

    private Map<String, Object> problemWithoutInstance(MockHttpServletResponse response) throws Exception {
        Map<String, Object> problem = json.readValue(response.getContentAsString(StandardCharsets.UTF_8),
                new TypeReference<LinkedHashMap<String, Object>>() { });
        problem.remove("instance");
        return problem;
    }

    private static MockHttpServletRequestBuilder withParams(MockHttpServletRequestBuilder request, String... query) {
        for (int i = 0; i < query.length; i += 2) {
            request.param(query[i], query[i + 1]);
        }
        return request;
    }

    private static List<String> ids(List<List<String>> records) {
        assertThat(String.join(",", records.get(0))).isEqualTo(HEADER);
        return records.subList(1, records.size()).stream().map(record -> record.get(0)).toList();
    }

    private static List<String> row(List<List<String>> records, String id) {
        return records.stream().filter(record -> record.get(0).equals(id)).findFirst().orElseThrow();
    }
}
