package ar.uba.fi.ingsoft1.product_example.model.task;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.model.task.valuation.HistoricalTaskValuation;
import ar.uba.fi.ingsoft1.product_example.model.task.valuation.TaskValuation;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Entity
@Table(
        name = "task",
        check = {
            @CheckConstraint(
                    name = "task_max_members_per_submission_at_least_1",
                    constraint = "max_members_per_submission >= 1"),
            @CheckConstraint(name = "task_max_participants_at_least_1", constraint = "max_participants >= 1"),
            @CheckConstraint(name = "task_due_date_after_posted_date", constraint = "due_date >= posted_date")
        })
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
@EntityListeners(AuditingEntityListener.class)
public class Task {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false, referencedColumnName = "id", updatable = false)
    private Group group;

    @Column(nullable = false, name = "category")
    @Getter(AccessLevel.NONE)
    private String categoryName;

    @ManyToOne(fetch = FetchType.LAZY, optional = false, cascade = CascadeType.ALL)
    @JoinColumns(
            value = {
                @JoinColumn(
                        name = "group_id",
                        referencedColumnName = "group_id",
                        insertable = false,
                        updatable = false,
                        nullable = false),
                @JoinColumn(
                        name = "category",
                        referencedColumnName = "name",
                        insertable = false,
                        updatable = false,
                        nullable = false)
            },
            foreignKey = @ForeignKey(name = "fk_task_group_category"))
    private GroupCategory groupCategory;

    @Column(nullable = false, name = "creator_user_id", updatable = false)
    @Getter(AccessLevel.NONE)
    private Long creatorId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "group_id", referencedColumnName = "group_id", insertable = false, updatable = false),
        @JoinColumn(
                name = "creator_user_id",
                referencedColumnName = "user_id",
                nullable = false,
                insertable = false,
                updatable = false)
    })
    private GroupMember creator;

    @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TaskSubmission> submissions = new ArrayList<>();

    @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("assignedAt ASC")
    private List<TaskParticipant> participantAssignments = new ArrayList<>();

    @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
    @Getter(AccessLevel.NONE)
    private List<TaskValuation> valuations = new ArrayList<>();

    public List<TaskValuation> getValuations() {
        return Collections.unmodifiableList(valuations);
    }

    @OneToMany(mappedBy = "task", cascade = CascadeType.ALL, orphanRemoval = true)
    @Getter(AccessLevel.NONE)
    private List<HistoricalTaskValuation> historicalValuations = new ArrayList<>();

    public List<HistoricalTaskValuation> getHistoricalValuations() {
        return Collections.unmodifiableList(historicalValuations);
    }

    @Column(nullable = false)
    @Setter
    private String title;

    @Column(nullable = false)
    @Min(value = 1, message = "maxMembersPerSubmission must be at least 1")
    @Setter
    private int maxMembersPerSubmission;

    @Column(nullable = false)
    @Min(value = 1, message = "maxParticipants must be at least 1")
    private int maxParticipants = 1;

    @Column(nullable = false)
    private boolean pointsDistributed;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Date postedDate = new Date();

    @Column
    @Setter
    private Date deletedAt;

    @NotNull
    @Column(nullable = false)
    @Setter
    private Date dueDate;

    @Column(nullable = false)
    @Setter
    @Enumerated(EnumType.STRING)
    private ApprovalMethod approvalMethod;

    @Column(nullable = false)
    @Setter
    @Enumerated(EnumType.STRING)
    private TaskPriority priority;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "task_evidence_types", joinColumns = @JoinColumn(name = "task_id"))
    @Column(name = "evidence_type", nullable = false)
    @Enumerated(EnumType.STRING)
    @Getter(AccessLevel.NONE)
    private Set<EvidenceType> evidenceTypes = new HashSet<>();

    @Column(nullable = false)
    @Getter(AccessLevel.NONE)
    private boolean evidenceRequired;

    public Set<EvidenceType> getEvidenceTypes() {
        return Collections.unmodifiableSet(evidenceTypes);
    }

    public boolean isEvidenceRequired() {
        return evidenceRequired;
    }

    public Optional<EvidenceType> getEvidenceType() {
        return evidenceTypes.stream().sorted().findFirst();
    }

    public void setEvidenceTypes(Set<EvidenceType> evidenceTypes) {
        this.evidenceTypes.clear();
        if (evidenceTypes != null) {
            this.evidenceTypes.addAll(evidenceTypes);
        }
        if (this.evidenceTypes.isEmpty()) {
            this.evidenceRequired = false;
        }
    }

    public void setEvidenceRequired(boolean evidenceRequired) {
        this.evidenceRequired = evidenceRequired && !evidenceTypes.isEmpty();
    }

    public void setEvidenceType(EvidenceType evidenceType) {
        setEvidenceTypes(evidenceType == null ? Set.of() : Set.of(evidenceType));
        setEvidenceRequired(evidenceType != null);
    }

    @Builder
    public Task(
            Group group,
            GroupCategory groupCategory,
            GroupMember creator,
            String title,
            int maxMembersPerSubmission,
            int maxParticipants,
            Date dueDate,
            ApprovalMethod approvalMethod,
            TaskPriority priority,
            Set<EvidenceType> evidenceTypes,
            boolean evidenceRequired,
            long initialValuation) {

        if (idsMismatch(group.getId(), groupCategory.getGroup().getId())
                || idsMismatch(group.getId(), creator.getGroup().getId()))
            throw new IllegalArgumentException("Task, GroupCategory, and Creator must belong to the same group");

        this.group = group;
        this.categoryName = groupCategory.getName();
        this.groupCategory = groupCategory;
        this.creator = creator;
        this.creatorId = creator.getUser().getId();
        this.title = title;
        this.maxMembersPerSubmission = maxMembersPerSubmission;
        if (maxParticipants < 1) {
            throw new IllegalArgumentException("maxParticipants must be at least 1");
        }
        this.maxParticipants = maxParticipants;
        setDueDate(dueDate);
        this.approvalMethod = approvalMethod;
        this.priority = priority;
        setEvidenceTypes(evidenceTypes);
        setEvidenceRequired(evidenceRequired);

        addHistoricalValuation(Instant.now(), initialValuation);
        setValuation(creator, initialValuation);
    }

    public Task(
            Group group,
            GroupCategory groupCategory,
            GroupMember creator,
            String title,
            int maxMembersPerSubmission,
            int maxParticipants,
            Date dueDate,
            ApprovalMethod approvalMethod,
            TaskPriority priority,
            EvidenceType evidenceType,
            long initialValuation) {
        this(
                group,
                groupCategory,
                creator,
                title,
                maxMembersPerSubmission,
                maxParticipants,
                dueDate,
                approvalMethod,
                priority,
                evidenceType == null ? Set.of() : Set.of(evidenceType),
                evidenceType != null,
                initialValuation);
    }

    public void setDueDate(Date dueDate) {
        if (dueDate == null) {
            throw new DueDateInvalidException("Due date is required");
        }
        if (dueDate.toInstant().isBefore(Instant.now())) {
            throw new DueDateInvalidException("Due date must be in the future");
        }
        this.dueDate = dueDate;
    }

    private boolean idsMismatch(Long id1, Long id2) {
        return id1 != null && id2 != null && !id1.equals(id2);
    }

    public boolean addParticipant(GroupMember participant) {
        if (!participant.getGroup().equals(group)) {
            throw new IllegalArgumentException("GroupMember must belong to the same group as the Task");
        }
        if (participantAssignments.stream()
                .anyMatch(assignment -> assignment.getParticipant().getId().equals(participant.getId()))) {
            return false;
        }
        if (participantAssignments.size() >= maxParticipants) {
            return false;
        }
        participantAssignments.add(new TaskParticipant(this, participant));
        return true;
    }

    public List<GroupMember> getParticipants() {
        return participantAssignments.stream()
                .map(TaskParticipant::getParticipant)
                .toList();
    }

    public void markPointsDistributed() {
        this.pointsDistributed = true;
    }

    public double getValuation() {
        return historicalValuations.stream()
                .max(Comparator.comparing(HistoricalTaskValuation::getClosingTime))
                .map(HistoricalTaskValuation::getValue)
                .orElse(0.0);
    }

    public void setCategory(GroupCategory groupCategory) {
        if (idsMismatch(group.getId(), groupCategory.getGroup().getId())) {
            throw new IllegalArgumentException("GroupCategory must belong to the same group as the Task");
        }
        this.groupCategory = groupCategory;
        this.categoryName = groupCategory.getName();
    }

    public TaskValuation setValuation(GroupMember member, long score) {
        if (!member.getGroup().equals(this.group)) {
            throw new IllegalArgumentException("GroupMember must belong to the same group as the Task");
        }

        TaskValuation valuation = valuations.stream()
                .filter(v -> v.getMember().equals(member))
                .findFirst()
                .orElse(null);

        if (valuation == null) {
            valuation = new TaskValuation(member, this, score);
            valuations.add(valuation);
        } else {
            valuation.setScore(score);
        }

        return valuation;
    }

    public HistoricalTaskValuation addHistoricalValuation(Instant closingTime, double value) {
        HistoricalTaskValuation historicalValuation = new HistoricalTaskValuation(this, closingTime, value);
        historicalValuations.add(historicalValuation);
        return historicalValuation;
    }

    public TaskStatus getStatus() {
        if (submissions != null
                && submissions.stream()
                        .anyMatch(submission -> submission.getStatus() == TaskSubmissionStatus.APPROVED)) {
            return TaskStatus.COMPLETED;
        } else if (deletedAt != null) {
            return TaskStatus.DELETED;
        } else if (Instant.now().isAfter(dueDate.toInstant())) {
            return TaskStatus.EXPIRED;
        } else {
            return TaskStatus.ACTIVE;
        }
    }

    public boolean requiresEvidence() {
        return this.evidenceRequired && !this.evidenceTypes.isEmpty();
    }

    public boolean acceptsEvidence() {
        return !this.evidenceTypes.isEmpty();
    }

    public boolean isOpen() {
        return getStatus().isOpen(this);
    }

    boolean hasPendingSubmission() {
        return submissions.stream().anyMatch(submission -> submission.getStatus() == TaskSubmissionStatus.PENDING);
    }
}
