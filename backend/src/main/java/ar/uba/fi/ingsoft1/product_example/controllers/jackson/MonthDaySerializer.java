package ar.uba.fi.ingsoft1.product_example.controllers.jackson;

import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;

public class MonthDaySerializer extends ValueSerializer<MonthDay> {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("MM-dd", Locale.ROOT);

    @Override
    public void serialize(MonthDay value, JsonGenerator generator, SerializationContext context) {
        generator.writeString(value.format(FORMATTER));
    }
}
