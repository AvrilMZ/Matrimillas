import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, test, vi } from "vitest";

import { LeaveGroupDialog } from "./LeaveGroupDialog";

const mocks = vi.hoisted(() => ({
  mutate: vi.fn(),
  reset: vi.fn(),
  navigate: vi.fn(),
  leavePreview: vi.fn(() => ({ data: { data: { groupBalance: 50 } }, isLoading: false, refetch: vi.fn() })),
}));

vi.mock("@/api/model", () => ({
  getGetGroupsQueryKey: () => ["groups"],
  getGetLeaderboardQueryKey: () => ["leaderboard"],
  getGetMembersQueryKey: () => ["members"],
  getGetUserQueryKey: () => ["user"],
  useGetGroupById: () => ({ data: { data: { name: "Family" } } }),
  useGetLeavePreview: mocks.leavePreview,
  useLeaveGroup: () => ({
    mutate: mocks.mutate,
    reset: mocks.reset,
    isPending: false,
    isError: false,
    error: null,
  }),
}));

vi.mock("wouter", () => ({
  useLocation: () => [null, mocks.navigate],
}));

const renderDialog = (props: Parameters<typeof LeaveGroupDialog>[0]) =>
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <LeaveGroupDialog {...props} />
    </QueryClientProvider>,
  );

describe("LeaveGroupDialog", () => {
  beforeEach(() => {
    mocks.mutate.mockReset();
    mocks.reset.mockReset();
    mocks.navigate.mockReset();
  });

  test("requires an admin to select the next owner and sends it", () => {
    renderDialog({
      groupId: 1,
      currentUsername: "admin",
      currentUserBalance: 50,
      isAdmin: true,
      members: [
        { username: "admin", role: "ADMIN" },
        { username: "reviewer", role: "REVIEWER" },
      ],
    });

    fireEvent.click(screen.getByRole("button", { name: "Leave group" }));

    expect(screen.getByText("Leave Family?")).toBeVisible();
    expect(screen.getByText("You will lose 50 points from this group.")).toBeVisible();
    expect(screen.getByRole("button", { name: "Confirm leaving group" })).toBeDisabled();

    fireEvent.change(screen.getByLabelText("New owner"), { target: { value: "reviewer" } });
    fireEvent.click(screen.getByRole("button", { name: "Confirm leaving group" }));

    expect(mocks.mutate).toHaveBeenCalledWith({
      groupId: 1,
      params: { newOwnerUsername: "reviewer" },
    });
  });

  test("regular members leave without choosing a new owner", () => {
    renderDialog({
      groupId: 2,
      currentUsername: "member",
      currentUserBalance: 20,
      isAdmin: false,
      members: [
        { username: "admin", role: "ADMIN" },
        { username: "member", role: "MEMBER" },
      ],
    });

    fireEvent.click(screen.getByRole("button", { name: "Leave group" }));

    expect(screen.queryByLabelText("New owner")).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: "Confirm leaving group" }));

    expect(mocks.mutate).toHaveBeenCalledWith({ groupId: 2, params: undefined });
  });

  test("sole members can leave and dissolve the group", () => {
    renderDialog({
      groupId: 3,
      currentUsername: "admin",
      currentUserBalance: 0,
      isAdmin: true,
      members: [{ username: "admin", role: "ADMIN" }],
    });

    fireEvent.click(screen.getByRole("button", { name: "Leave group" }));

    expect(
      screen.getByText(
        "You are the only member of this group. Leaving will dissolve the group. Group balances will be settled and debts will be canceled.",
      ),
    ).toBeVisible();
    expect(screen.queryByLabelText("New owner")).not.toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: "Confirm leaving group" }));

    expect(mocks.mutate).toHaveBeenCalledWith({ groupId: 3, params: undefined });
  });

  test("global negative balance blocks leaving", () => {
    renderDialog({
      groupId: 4,
      currentUsername: "member",
      currentUserBalance: -10,
      isAdmin: false,
      members: [
        { username: "admin", role: "ADMIN" },
        { username: "member", role: "MEMBER" },
      ],
    });

    fireEvent.click(screen.getByRole("button", { name: "Leave group" }));

    expect(screen.getByText("You cannot leave while your balance is negative.")).toBeVisible();
    expect(screen.getByRole("button", { name: "Confirm leaving group" })).toBeDisabled();
  });

  test("group negative balance blocks leaving", () => {
    mocks.leavePreview.mockReturnValue({
      data: { data: { groupBalance: -5 } },
      isLoading: false,
      refetch: vi.fn(),
    });

    renderDialog({
      groupId: 5,
      currentUsername: "member",
      currentUserBalance: 20,
      isAdmin: false,
      members: [
        { username: "admin", role: "ADMIN" },
        { username: "member", role: "MEMBER" },
      ],
    });

    fireEvent.click(screen.getByRole("button", { name: "Leave group" }));

    expect(screen.getByText("You cannot leave while your balance is negative.")).toBeVisible();
    expect(screen.getByRole("button", { name: "Confirm leaving group" })).toBeDisabled();
  });

  test("preview loading blocks leaving", () => {
    mocks.leavePreview.mockReturnValue({ data: undefined, isLoading: true, refetch: vi.fn() });

    renderDialog({
      groupId: 6,
      currentUsername: "member",
      currentUserBalance: 20,
      isAdmin: false,
      members: [
        { username: "admin", role: "ADMIN" },
        { username: "member", role: "MEMBER" },
      ],
    });

    fireEvent.click(screen.getByRole("button", { name: "Leave group" }));

    expect(screen.getByRole("button", { name: "Confirm leaving group" })).toBeDisabled();
  });
});
