package com.example.facilities.workorder.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.facilities.workorder.Category;
import com.example.facilities.workorder.Priority;
import com.example.facilities.workorder.Status;
import com.example.facilities.workorder.WorkOrder;
import com.example.facilities.workorder.WorkOrderRepository;
import com.example.facilities.workorder.WorkOrderService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class WorkOrderCsvTest {

    private static final Instant START = Instant.parse("2026-03-02T09:00:00Z");

    @Test
    void headerMatchesTheElevenColumnsInOrder() {
        assertThat(WorkOrderCsv.HEADER)
                .isEqualTo("ID,Title,Location,Category,Priority,Status,Assignee,Requester,Created at,Due at,Overdue");
        assertThat(WorkOrderCsv.write(List.of(), order -> false)).isEqualTo(WorkOrderCsv.HEADER + "\r\n");
    }

    @Test
    void plainValuesAreWrittenUnquoted() {
        assertThat(WorkOrderCsv.field("Leak near server racks")).isEqualTo("Leak near server racks");
        assertThat(WorkOrderCsv.field("Tower A · Floor 3")).isEqualTo("Tower A · Floor 3");
        assertThat(WorkOrderCsv.field("1+1=2")).isEqualTo("1+1=2");
        assertThat(WorkOrderCsv.field("a'b")).isEqualTo("a'b");
    }

    @Test
    void nullAndEmptyBecomeAnEmptyCell() {
        assertThat(WorkOrderCsv.field(null)).isEmpty();
        assertThat(WorkOrderCsv.field("")).isEmpty();
    }

    @Test
    void commasQuotesAndLineBreaksAreQuotedWithDoubledQuotes() {
        assertThat(WorkOrderCsv.field("a,b")).isEqualTo("\"a,b\"");
        assertThat(WorkOrderCsv.field("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(WorkOrderCsv.field("line1\nline2")).isEqualTo("\"line1\nline2\"");
        assertThat(WorkOrderCsv.field("line1\rline2")).isEqualTo("\"line1\rline2\"");
        assertThat(WorkOrderCsv.field("line1\r\nline2")).isEqualTo("\"line1\r\nline2\"");
        assertThat(WorkOrderCsv.field("\"")).isEqualTo("\"\"\"\"");
    }

    @Test
    void formulaLeadCharactersGetALeadingApostrophe() {
        assertThat(WorkOrderCsv.field("=1+1")).isEqualTo("'=1+1");
        assertThat(WorkOrderCsv.field("+44 20 7946 0000")).isEqualTo("'+44 20 7946 0000");
        assertThat(WorkOrderCsv.field("-5 degrees")).isEqualTo("'-5 degrees");
        assertThat(WorkOrderCsv.field("@ops")).isEqualTo("'@ops");
        assertThat(WorkOrderCsv.field("\tcmd")).isEqualTo("'\tcmd");
        assertThat(WorkOrderCsv.field("=")).isEqualTo("'=");
    }

    @Test
    void aLeadingCarriageReturnIsNeutralizedAndThenQuoted() {
        assertThat(WorkOrderCsv.field("\rcmd")).isEqualTo("\"'\rcmd\"");
    }

    @Test
    void aValueThatIsNeutralizedAndQuotedGetsBoth() {
        String value = "=HYPERLINK(\"http://x\",\"y\")";
        String cell = WorkOrderCsv.field(value);

        assertThat(cell).isEqualTo("\"'=HYPERLINK(\"\"http://x\"\",\"\"y\"\")\"");
        assertThat(CsvTestReader.read(cell + "\r\n")).containsExactly(List.of("'" + value));
    }

    @Test
    void recordsUseEnumCodesIsoTimestampsAndCrlf() {
        WorkOrderService service = new WorkOrderService(new WorkOrderRepository(),
                Clock.fixed(START, ZoneOffset.UTC));
        WorkOrder unassigned = service.create(new CreateWorkOrderRequest(
                "Leak, \"big\"", null, "Tower A", Category.PLUMBING, Priority.HIGH, "Casey Nguyen"));
        WorkOrder assigned = service.create(new CreateWorkOrderRequest(
                "=1+1", null, "Tower B", Category.HVAC, Priority.URGENT, "Sam Rivera"));
        service.assign(assigned.id(), "Priya Shah");
        service.changeStatus(assigned.id(), Status.IN_PROGRESS, null);

        String csv = WorkOrderCsv.write(List.of(unassigned, assigned), order -> order == assigned);

        assertThat(csv).isEqualTo(WorkOrderCsv.HEADER + "\r\n"
                + unassigned.id() + ",\"Leak, \"\"big\"\"\",Tower A,PLUMBING,HIGH,OPEN,,Casey Nguyen,"
                + "2026-03-02T09:00:00Z,2026-03-03T09:00:00Z,false\r\n"
                + assigned.id() + ",'=1+1,Tower B,HVAC,URGENT,IN_PROGRESS,Priya Shah,Sam Rivera,"
                + "2026-03-02T09:00:00Z,2026-03-02T13:00:00Z,true\r\n");
    }
}
