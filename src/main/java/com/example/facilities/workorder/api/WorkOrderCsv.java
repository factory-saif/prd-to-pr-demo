package com.example.facilities.workorder.api;

import com.example.facilities.workorder.WorkOrder;
import java.time.Instant;
import java.util.List;
import java.util.function.Predicate;

final class WorkOrderCsv {

    static final String HEADER =
            "ID,Title,Location,Category,Priority,Status,Assignee,Requester,Created at,Due at,Overdue";

    private static final String RECORD_END = "\r\n";

    private WorkOrderCsv() {
    }

    static String write(List<WorkOrder> orders, Predicate<WorkOrder> overdue) {
        StringBuilder csv = new StringBuilder(HEADER).append(RECORD_END);
        for (WorkOrder order : orders) {
            csv.append(String.join(",",
                            field(order.id()),
                            field(order.title()),
                            field(order.location()),
                            field(order.category().name()),
                            field(order.priority().name()),
                            field(order.status().name()),
                            field(order.assignee()),
                            field(order.requester()),
                            field(timestamp(order.createdAt())),
                            field(timestamp(order.dueAt())),
                            field(Boolean.toString(overdue.test(order)))))
                    .append(RECORD_END);
        }
        return csv.toString();
    }

    /**
     * Neutralizes spreadsheet formulas (OWASP CSV injection) before RFC 4180 quoting, so a
     * neutralized value that also needs quoting keeps its leading {@code '} inside the quotes.
     */
    static String field(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String text = startsLikeFormula(value) ? "'" + value : value;
        if (needsQuoting(text)) {
            return '"' + text.replace("\"", "\"\"") + '"';
        }
        return text;
    }

    private static boolean startsLikeFormula(String value) {
        return switch (value.charAt(0)) {
            case '=', '+', '-', '@', '\t', '\r' -> true;
            default -> false;
        };
    }

    private static boolean needsQuoting(String value) {
        return value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0;
    }

    private static String timestamp(Instant instant) {
        return instant == null ? null : instant.toString();
    }
}
