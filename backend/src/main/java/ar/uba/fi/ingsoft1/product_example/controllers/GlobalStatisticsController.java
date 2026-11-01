package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.schemas.user.GlobalStatisticsDTO;
import ar.uba.fi.ingsoft1.product_example.services.GlobalStatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Admin Statistics")
public class GlobalStatisticsController {
    private final GlobalStatisticsService globalStatisticsService;

    @GetMapping(path = "/admin/statistics", produces = "application/json")
    @Operation(summary = "Get aggregated platform statistics (superadmin only)")
    @ApiResponse(responseCode = "200", description = "Aggregated platform statistics returned")
    @ApiResponse(responseCode = "403", description = "Superadmin permission required")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<GlobalStatisticsDTO> getGlobalStatistics() {
        return ResponseEntity.ok(globalStatisticsService.getGlobalStatistics());
    }
}
