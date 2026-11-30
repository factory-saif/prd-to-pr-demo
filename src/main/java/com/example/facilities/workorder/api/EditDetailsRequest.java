package com.example.facilities.workorder.api;

import com.example.facilities.workorder.Category;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.IOException;

public record EditDetailsRequest(
        @Size(min = 1, max = 120) @Pattern(regexp = NOT_BLANK, message = "must not be blank") String title,
        @Size(min = 1, max = 120) @Pattern(regexp = NOT_BLANK, message = "must not be blank") String location,
        @Size(max = 2000) String description,
        @JsonDeserialize(using = EditDetailsRequest.NamedCategoryDeserializer.class) Category category) {

    // Needs a character that neither String.trim() (<= U+0020) nor Character.isWhitespace removes,
    // so the service never stores an empty or whitespace-only value.
    static final String NOT_BLANK = "(?s).*[^\\p{javaWhitespace}\\x00-\\x20].*";

    // Jackson maps numeric enum ordinals by default (0 and "0" would mean HVAC).
    // Only the documented names are accepted; anything else becomes a 400.
    static class NamedCategoryDeserializer extends StdDeserializer<Category> {

        NamedCategoryDeserializer() {
            super(Category.class);
        }

        @Override
        public Category deserialize(JsonParser parser, DeserializationContext context) throws IOException {
            if (!parser.hasToken(JsonToken.VALUE_STRING)) {
                return (Category) context.handleUnexpectedToken(Category.class, parser);
            }
            String name = parser.getText();
            for (Category category : Category.values()) {
                if (category.name().equals(name)) {
                    return category;
                }
            }
            return (Category) context.handleWeirdStringValue(Category.class, name, "not a category name");
        }
    }
}
