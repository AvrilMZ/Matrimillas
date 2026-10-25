package ar.uba.fi.ingsoft1.product_example.controllers.jackson;

import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

public class MonthDayDeserializer extends ValueDeserializer<MonthDay> {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("MM-dd", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);

    @Override
    public MonthDay deserialize(JsonParser parser, DeserializationContext context) {

        if (!parser.hasToken(JsonToken.VALUE_STRING)) {
            throw context.weirdStringException(
                    parser.getValueAsString(), MonthDay.class, "Expected a date string in MM-dd format");
        }

        String value = parser.getString();

        try {
            return MonthDay.parse(value, FORMATTER);
        } catch (DateTimeParseException e) {
            throw context.weirdStringException(value, MonthDay.class, "Expected a valid calendar date in MM-dd format");
        }
    }
}
