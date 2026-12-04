package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.controllers.jackson.MonthDaySerializer;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.MonthDay;
import tools.jackson.databind.annotation.JsonSerialize;

@Schema(description = "Bonus rule that applies within a yearly date range")
public record DateRuleDTO(
        @Schema(description = "Unique identifier of the bonus rule", example = "10") Long id,
        @Schema(description = "Identifier of the group the rule belongs to", example = "1") Long groupId,
        @Schema(
                        description = "Concrete type of the bonus rule",
                        example = DateRule.RULE_NAME,
                        allowableValues = {DateRule.RULE_NAME})
                String type,
        @Schema(description = "Descriptive name of the rule", example = "October bonus") String name,
        @Schema(description = "Mathematical operation applied", example = "SUM") BonusAction action,
        @Schema(description = "Value or multiplier applied", example = "5") Double value,
        @Schema(description = "Indicates whether the rule is currently active for the group", example = "true")
                Boolean active,
        @JsonSerialize(using = MonthDaySerializer.class)
                @Schema(
                        description = "The (inclusive) completion window start in MM-DD format",
                        type = "string",
                        example = "10-01",
                        pattern = "^(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])$")
                MonthDay rangeStart,
        @JsonSerialize(using = MonthDaySerializer.class)
                @Schema(
                        description = "The (exclusive) completion window end in MM-DD format",
                        type = "string",
                        example = "10-31",
                        pattern = "^(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])$")
                MonthDay rangeEnd)
        implements BonusRuleDTO {}
