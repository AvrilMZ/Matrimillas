import { render, screen } from "@testing-library/react";
import { describe, expect, test, vi } from "vitest";

import type { TaskDTO } from "@/api/schemas";
import { addDaysToToday } from "@/config/date";

import { TaskDetails } from "./TaskDetails";

const createTask = (overrides: Partial<TaskDTO> = {}): TaskDTO => ({
  taskId: 1,
  status: "ACTIVE",
  title: "Clean kitchen",
  maxMembersPerSubmission: 1,
  maxParticipants: 2,
  participants: [],
  creatorUsername: "alice",
  dueDate: addDaysToToday(1),
  approvalMethod: "NO_APPROVAL_NEEDED",
  priority: "MEDIUM",
  evidenceType: null,
  categoryName: "Household",
  creator: "alice",
  averageValuation: 5,
  bonusPreview: {
    baseValue: 5,
    finalValue: 5,
    hasActiveBonusRules: false,
    appliedRuleNames: [],
  },
  ...overrides,
});

const renderDetails = ({
  task,
  currentUsername = "bob",
  canAssignOthers = false,
}: {
  task: TaskDTO;
  currentUsername?: string;
  canAssignOthers?: boolean;
}) =>
  render(
    <TaskDetails
      task={task}
      currentUsername={currentUsername}
      members={[
        { username: "alice", role: "ADMIN" },
        { username: "bob", role: "MEMBER" },
      ]}
      canAssignOthers={canAssignOthers}
      selectedAssignee=""
      assignmentPending={false}
      onJoin={vi.fn()}
      onSelectAssignee={vi.fn()}
      onAssignSelected={vi.fn()}
      onBack={vi.fn()}
      onSubmit={vi.fn()}
      onViewSubmissions={vi.fn()}
    />,
  );

describe("TaskDetails participants", () => {
  test("a task without participants can be joined and cannot be submitted yet", () => {
    renderDetails({ task: createTask() });

    expect(screen.getByText("No participants yet. Group members can join.")).toBeVisible();
    expect(screen.getByText("No one has joined yet. Join this activity to enable submissions.")).toBeVisible();
    expect(screen.getByRole("button", { name: "Join activity" })).toBeEnabled();
    expect(screen.getByRole("button", { name: "Submit task" })).toBeDisabled();
  });

  test("participants can submit the task", () => {
    renderDetails({
      task: createTask({
        participants: [{ username: "bob", pointsAwarded: 0 }],
      }),
    });

    expect(screen.getByText("You are assigned to this activity.")).toBeVisible();
    expect(screen.queryByRole("button", { name: "Join activity" })).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Submit task" })).toBeEnabled();
  });

  test("non-participants cannot join or submit a full task", () => {
    renderDetails({
      task: createTask({
        maxParticipants: 1,
        participants: [{ username: "alice", pointsAwarded: 0 }],
      }),
    });

    expect(screen.getByText("This activity is full.")).toBeVisible();
    expect(screen.queryByRole("button", { name: "Join activity" })).not.toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Submit task" })).toBeDisabled();
  });

  test("the creator can assign a participant after creation", () => {
    renderDetails({ task: createTask(), currentUsername: "alice", canAssignOthers: true });

    expect(screen.getByRole("combobox", { name: "Assign a group member" })).toBeVisible();
    expect(screen.getByRole("option", { name: "bob" })).toBeVisible();
  });
});

describe("TaskDetails bonus rules", () => {
  test("shows the value if submitted today even without active bonus rules", () => {
    renderDetails({ task: createTask() });

    expect(screen.getByText("Value if submitted today")).toBeVisible();
    expect(screen.getByText("No active bonus rules for this task.")).toBeVisible();
  });

  test("shows the base value and the boosted value that applies today", () => {
    renderDetails({
      task: createTask({
        bonusPreview: {
          baseValue: 5,
          finalValue: 10,
          hasActiveBonusRules: true,
          appliedRuleNames: ["Weekend Double Points"],
        },
      }),
    });

    expect(screen.getByText("Base value")).toBeVisible();
    expect(screen.getByText("5 points")).toBeVisible();
    expect(screen.getByText("Value if submitted today")).toBeVisible();
    expect(screen.getByText("10 points")).toBeVisible();
    expect(screen.getByText("Weekend Double Points")).toBeVisible();
  });

  test("explains when active rules do not apply today", () => {
    renderDetails({
      task: createTask({
        bonusPreview: {
          baseValue: 5,
          finalValue: 5,
          hasActiveBonusRules: true,
          appliedRuleNames: [],
        },
      }),
    });

    expect(screen.getByText("No bonus rules apply today. You would earn the base value.")).toBeVisible();
  });
});
