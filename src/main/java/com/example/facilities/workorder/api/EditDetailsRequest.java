package com.example.facilities.workorder.api;

import com.example.facilities.workorder.Category;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record EditDetailsRequest(
        @Size(min = 1, max = 120) @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") String title,
        @Size(min = 1, max = 120) @Pattern(regexp = "(?s).*\\S.*", message = "must not be blank") String location,
        @Size(max = 2000) String description,
        Category category) {
}
