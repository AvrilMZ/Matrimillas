import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, test, vi } from "vitest";

import { BonusRuleForm } from "./BonusRuleForm";

const { mutateAsync } = vi.hoisted(() => ({ mutateAsync: vi.fn() }));

vi.mock("@/api/model", () => ({
  useCreateBonusRule: () => ({ mutateAsync, error: null }),
  useGetCategories: () => ({
    data: { data: [{ name: "Chores" }] },
    isPending: false,
    isError: false,
  }),
}));

describe("BonusRuleForm", () => {
  beforeEach(() => {
    mutateAsync.mockReset();
    mutateAsync.mockResolvedValue({});
  });

  test("waits until submit to show validation errors", async () => {
    render(<BonusRuleForm groupId={1} onCancel={() => {}} onCreated={() => {}} />);

    expect(screen.queryByText("Rule name cannot be blank")).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Create rule" }));

    expect(await screen.findByText("Rule name cannot be blank")).toBeVisible();
    expect(mutateAsync).not.toHaveBeenCalled();
  });

  test("sends the generated birthday request shape", async () => {
    render(<BonusRuleForm groupId={1} onCancel={() => {}} onCreated={() => {}} />);

    fireEvent.change(screen.getByLabelText("Name:"), { target: { value: "Birthday bonus" } });
    fireEvent.change(screen.getByLabelText("Value:"), { target: { value: "2" } });

    fireEvent.click(screen.getByRole("button", { name: "Create rule" }));

    await waitFor(() => expect(mutateAsync).toHaveBeenCalledTimes(1));
    expect(mutateAsync).toHaveBeenCalledWith({
      groupId: 1,
      data: {
        type: "birthday",
        name: "Birthday bonus",
        action: "SUM",
        value: 2,
      },
    });
  });

  test("sends the generated weekend request shape", async () => {
    render(<BonusRuleForm groupId={1} onCancel={() => {}} onCreated={() => {}} />);

    fireEvent.change(screen.getByLabelText("Name:"), { target: { value: "Weekend bonus" } });
    fireEvent.change(screen.getByLabelText("Type:"), { target: { value: "weekend" } });
    fireEvent.change(screen.getByLabelText("Value:"), { target: { value: "2" } });

    fireEvent.click(screen.getByRole("button", { name: "Create rule" }));

    await waitFor(() => expect(mutateAsync).toHaveBeenCalledTimes(1));
    expect(mutateAsync).toHaveBeenCalledWith({
      groupId: 1,
      data: {
        type: "weekend",
        name: "Weekend bonus",
        action: "SUM",
        value: 2,
      },
    });
  });

  test("sends the generated combo request shape", async () => {
    render(<BonusRuleForm groupId={1} onCancel={() => {}} onCreated={() => {}} />);

    fireEvent.change(screen.getByLabelText("Name:"), { target: { value: "Weekly combo" } });
    fireEvent.change(screen.getByLabelText("Type:"), { target: { value: "combo" } });
    fireEvent.change(screen.getByLabelText("Value:"), { target: { value: "3" } });
    fireEvent.change(screen.getByLabelText("Category:"), { target: { value: "Chores" } });
    fireEvent.change(screen.getByLabelText("Reset period:"), { target: { value: "WEEKLY" } });
    fireEvent.change(screen.getByLabelText("Tasks to complete:"), { target: { value: "4" } });

    fireEvent.click(screen.getByRole("button", { name: "Create rule" }));

    await waitFor(() => expect(mutateAsync).toHaveBeenCalledTimes(1));
    expect(mutateAsync).toHaveBeenCalledWith({
      groupId: 1,
      data: {
        type: "combo",
        name: "Weekly combo",
        action: "SUM",
        value: 3,
        periodicity: "WEEKLY",
        tasksCompleted: 4,
        taskCategory: "Chores",
      },
    });
  });

  test("sends the generated date request shape and masks the year", async () => {
    render(<BonusRuleForm groupId={1} onCancel={() => {}} onCreated={() => {}} />);

    fireEvent.change(screen.getByLabelText("Name:"), { target: { value: "October bonus" } });
    fireEvent.change(screen.getByLabelText("Type:"), { target: { value: "date" } });
    fireEvent.change(screen.getByLabelText("Value:"), { target: { value: "5" } });

    const start = screen.getByLabelText("Start date (MM-DD):");
    const end = screen.getByLabelText("End date (MM-DD):");

    fireEvent.change(start, { target: { value: "2025-10-01" } });
    fireEvent.change(end, { target: { value: "2025-10-31" } });

    expect(start).toHaveValue("10-01");
    expect(end).toHaveValue("10-31");

    fireEvent.click(screen.getByRole("button", { name: "Create rule" }));

    await waitFor(() => expect(mutateAsync).toHaveBeenCalledTimes(1));
    expect(mutateAsync).toHaveBeenCalledWith({
      groupId: 1,
      data: {
        type: "date",
        name: "October bonus",
        action: "SUM",
        value: 5,
        rangeStart: "10-01",
        rangeEnd: "10-31",
      },
    });
  });
});
