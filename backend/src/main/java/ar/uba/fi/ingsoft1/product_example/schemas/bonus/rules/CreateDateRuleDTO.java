package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.controllers.jackson.MonthDayDeserializer;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.MonthDay;
import tools.jackson.databind.annotation.JsonDeserialize;

public record CreateDateRuleDTO(
        @Schema(
                        description = "Type of the date rule",
                        example = DateRule.RULE_NAME,
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        allowableValues = {DateRule.RULE_NAME})
                String type,
        @NotNull(message = "Value is required") @Positive(message = "Value must be positive") Double value,
        @Schema(description = "Descriptive name of the rule", example = "Weekend Double Points")
                @NotBlank(message = "Rule name cannot be blank")
                String name,
        @Schema(description = "Mathematical operation (SUM or PRODUCT)", example = "PRODUCT")
                @NotNull(message = "Action type is required")
                BonusAction action,
        @NotNull(message = "Start date is required")
                @JsonDeserialize(using = MonthDayDeserializer.class)
                @Schema(
                        description = "The (inclusive) completion window start in MM-DD format",
                        example = "10-01",
                        type = "string",
                        pattern = "^(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])$")
                MonthDay rangeStart,
        @NotNull(message = "End date is required")
                @JsonDeserialize(using = MonthDayDeserializer.class)
                @Schema(
                        description = "The (exclusive) completion window end in MM-DD format",
                        example = "10-31",
                        type = "string",
                        pattern = "^(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])$")
                MonthDay rangeEnd)
        implements CreateBonusRuleRequest {}
