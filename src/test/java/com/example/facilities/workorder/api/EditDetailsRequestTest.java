package com.example.facilities.workorder.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.facilities.workorder.WorkOrderService;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import org.junit.jupiter.api.Test;

class EditDetailsRequestTest {

    @Test
    void titleAndLocationValidateWithTheServiceVisibleTextRule() throws Exception {
        for (String field : List.of("title", "location")) {
            Pattern pattern = EditDetailsRequest.class.getDeclaredField(field).getAnnotation(Pattern.class);
            assertThat(pattern).as(field).isNotNull();
            assertThat(pattern.regexp()).as(field).isEqualTo(WorkOrderService.VISIBLE_TEXT);
        }
    }
}
