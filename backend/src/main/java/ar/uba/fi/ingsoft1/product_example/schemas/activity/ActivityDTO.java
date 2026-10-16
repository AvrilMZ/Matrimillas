package ar.uba.fi.ingsoft1.product_example.schemas.activity;

import ar.uba.fi.ingsoft1.product_example.model.activity.Activity;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityStatus;
import ar.uba.fi.ingsoft1.product_example.model.activity.ApprovalMode;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ActivityDTO {

    private final Long id;
    private final String name;
    private final String description;
    private final LocalDate deadline;
    private final boolean isPredefined;
    private final ActivityStatus status;
    private final ApprovalMode approvalMode;
    private final LocalDateTime createdAt;
    private final String createdByUsername;

    private ActivityDTO(Builder builder) {
        this.id = builder.id;
        this.name = builder.name;
        this.description = builder.description;
        this.deadline = builder.deadline;
        this.isPredefined = builder.isPredefined;
        this.status = builder.status;
        this.approvalMode = builder.approvalMode;
        this.createdAt = builder.createdAt;
        this.createdByUsername = builder.createdByUsername;
    }

    public static ActivityDTO fromEntity(Activity activity) {
        return new Builder()
                .id(activity.getId())
                .name(activity.getName())
                .description(activity.getDescription())
                .deadline(activity.getDeadline())
                .isPredefined(activity.isPredefined())
                .status(activity.getStatus())
                .approvalMode(activity.getApprovalMode())
                .createdAt(activity.getCreatedAt())
                .createdByUsername(
                        activity.getCreatedBy() != null
                                ? activity.getCreatedBy().getUsername()
                                : null)
                .build();
    }

    public static class Builder {
        private Long id;
        private String name;
        private String description;
        private LocalDate deadline;
        private boolean isPredefined = false;
        private ActivityStatus status;
        private ApprovalMode approvalMode;
        private LocalDateTime createdAt;
        private String createdByUsername;

        public Builder id(Long id) {
            this.id = id;
            return this;
        }

        public Builder name(String name) {
            this.name = name;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder deadline(LocalDate deadline) {
            this.deadline = deadline;
            return this;
        }

        public Builder isPredefined(boolean isPredefined) {
            this.isPredefined = isPredefined;
            return this;
        }

        public Builder status(ActivityStatus status) {
            this.status = status;
            return this;
        }

        public Builder approvalMode(ApprovalMode approvalMode) {
            this.approvalMode = approvalMode;
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
            return this;
        }

        public Builder createdByUsername(String createdByUsername) {
            this.createdByUsername = createdByUsername;
            return this;
        }

        public ActivityDTO build() {
            return new ActivityDTO(this);
        }
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public boolean isPredefined() {
        return isPredefined;
    }

    public ActivityStatus getStatus() {
        return status;
    }

    public ApprovalMode getApprovalMode() {
        return approvalMode;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getCreatedByUsername() {
        return createdByUsername;
    }
}
