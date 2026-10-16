package ar.uba.fi.ingsoft1.product_example.schemas.activity;

import ar.uba.fi.ingsoft1.product_example.model.activity.ApprovalMode;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDate;

public class ActivityCreateDTO {

    @NotBlank
    private String name;

    private String description;

    @FutureOrPresent
    private LocalDate deadline;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    private ApprovalMode approvalMode = ApprovalMode.ONE_REVIEWER;

    public ApprovalMode getApprovalMode() {
        return approvalMode;
    }

    public void setApprovalMode(ApprovalMode approvalMode) {
        this.approvalMode = approvalMode;
    }
}
