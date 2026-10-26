package ar.uba.fi.ingsoft1.product_example.model.bonus.rules;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;

@Converter(autoApply = true)
public class MonthDayConverter implements AttributeConverter<MonthDay, String> {

    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("MM-dd", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);

    @Override
    public String convertToDatabaseColumn(MonthDay attribute) {
        return attribute == null ? null : attribute.format(FORMATTER);
    }

    @Override
    public MonthDay convertToEntityAttribute(String dbData) {
        return dbData == null ? null : MonthDay.parse(dbData, FORMATTER);
    }
}
