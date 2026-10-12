package ar.uba.fi.ingsoft1.product_example.schemas.groupcategory;

import ar.uba.fi.ingsoft1.product_example.common.ValidationPatterns;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.Optional;

public record ModifyGroupCategory(
        @Schema(
                        example = "Chore",
                        description = "Alphanumeric name between 3 and 32 characters",
                        minLength = 3,
                        maxLength = 32,
                        pattern = ValidationPatterns.ALPHANUMERIC)
                Optional<
                                @Size(min = 3, max = 32, message = "Name must be between 3 and 32 characters")
                                @Pattern(
                                        regexp = ValidationPatterns.ALPHANUMERIC,
                                        message = "Name must be alphanumeric")
                                String>
                        name,
        @Schema(
                        example = "5",
                        minimum = "1",
                        description = "Maximum number of submissions for the group category",
                        nullable = true)
                Optional<@Min(value = 1, message = "Maximum submissions must be at least 1") Integer> maxSubmissions,
        @Schema(
                        type = "string",
                        format = "duration",
                        example = "PT1H",
                        description =
                                "Cooldown period between submissions for the group category in ISO-8601 duration format",
                        nullable = true)
                Optional<Duration> cooldown) {}
