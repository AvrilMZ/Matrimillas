package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.schemas.audit.AuditLogEntryDTO;
import ar.uba.fi.ingsoft1.product_example.services.AuditLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@Tag(name = "Admin Audit Log")
public class AuditLogController {
    private final AuditLogService auditLogService;

    @GetMapping(path = "/admin/audit-log", produces = "application/json")
    @Operation(summary = "Get platform audit log (superadmin only)")
    @ApiResponse(responseCode = "200", description = "Audit log entries returned")
    @ApiResponse(responseCode = "403", description = "Superadmin permission required")
    @PreAuthorize("hasRole('SUPERADMIN')")
    public ResponseEntity<List<AuditLogEntryDTO>> getAuditLog() {
        return ResponseEntity.ok(auditLogService.getAuditLog());
    }
}
