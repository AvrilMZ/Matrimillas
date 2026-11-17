package ar.uba.fi.ingsoft1.product_example.schemas.common;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import org.springframework.data.domain.Page;

@Schema(description = "A page of results with pagination metadata")
public record PagedResponse<T>(
        @Schema(description = "Items in this page") List<T> content,
        @Schema(description = "Zero-based page index", example = "0") int page,
        @Schema(description = "Maximum number of items per page", example = "20") int size,
        @Schema(description = "Total number of items across all pages", example = "143") long totalElements,
        @Schema(description = "Total number of pages", example = "8") int totalPages,
        @Schema(description = "Whether this is the last page") boolean last) {

    public static <T> PagedResponse<T> from(Page<T> page) {
        return new PagedResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isLast());
    }
}
