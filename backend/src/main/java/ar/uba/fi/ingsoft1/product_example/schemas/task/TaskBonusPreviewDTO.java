package ar.uba.fi.ingsoft1.product_example.schemas.task;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Preview of the bonus points a task would award if submitted today")
public record TaskBonusPreviewDTO(
        @Schema(example = "5", description = "Value of the task before applying bonus rules") double baseValue,
        @Schema(example = "10", description = "Value of the task after applying the bonus rules that apply today")
                double finalValue,
        @Schema(example = "true", description = "Whether the task can receive bonus points from active rules")
                boolean hasActiveBonusRules,
        @Schema(description = "Names of the active bonus rules that apply to a submission made today")
                List<String> appliedRuleNames) {}
