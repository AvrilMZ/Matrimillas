import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, test, vi } from "vitest";

import { KickMemberDialog } from "./KickMemberDialog";

const mocks = vi.hoisted(() => ({
  mutate: vi.fn(),
  reset: vi.fn(),
  isPending: false,
  isError: false,
  error: null as unknown as { info?: { detail?: string } } | null,
  onClose: vi.fn(),
  onKicked: vi.fn(),
}));

vi.mock("@/api/model", () => ({
  getGetGroupsQueryKey: () => ["groups"],
  getGetLeaderboardQueryKey: () => ["leaderboard"],
  getGetMembersQueryKey: () => ["members"],
  getGetUserQueryKey: () => ["user"],
  useKickMember: () => ({
    mutate: mocks.mutate,
    reset: mocks.reset,
    isPending: mocks.isPending,
    isError: mocks.isError,
    error: mocks.error,
  }),
}));

const members = [
  { username: "member1", role: "MEMBER" },
  { username: "member2", role: "REVIEWER" },
];

const renderDialog = (props: Partial<Parameters<typeof KickMemberDialog>[0]>) =>
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <KickMemberDialog
        groupId={1}
        members={members}
        open={true}
        onClose={mocks.onClose}
        onKicked={mocks.onKicked}
        {...props}
      />
    </QueryClientProvider>,
  );

describe("KickMemberDialog", () => {
  beforeEach(() => {
    mocks.mutate.mockReset();
    mocks.reset.mockReset();
    mocks.onClose.mockReset();
    mocks.onKicked.mockReset();
    mocks.isPending = false;
    mocks.isError = false;
    mocks.error = null as unknown as { info?: { detail?: string } } | null;
  });

  test("renders member select with eligible members", () => {
    renderDialog({});

    expect(screen.getByRole("button", { name: "Confirm kicking member" })).toBeDisabled();
    expect(screen.getByLabelText("Member")).toBeInTheDocument();
    expect(screen.getByText("member1")).toBeInTheDocument();
    expect(screen.getByText("member2")).toBeInTheDocument();
  });

  test("calls mutate with groupId and selected username on confirm", () => {
    renderDialog({});

    const select = screen.getByLabelText("Member") as HTMLSelectElement;
    fireEvent.change(select, { target: { value: "member1" } });
    fireEvent.submit(screen.getByTestId("kick-form"));

    expect(mocks.mutate).toHaveBeenCalledWith({
      groupId: 1,
      username: "member1",
    });
  });

  test("confirm button is disabled when no member is selected", () => {
    renderDialog({});

    expect(screen.getByRole("button", { name: "Confirm kicking member" })).toBeDisabled();
  });

  test("calls onClose when clicking Cancel", () => {
    renderDialog({});

    fireEvent.click(screen.getByRole("button", { name: "Cancel" }));

    expect(mocks.onClose).toHaveBeenCalled();
  });

  test("shows error message when backend returns error", () => {
    mocks.isError = true;
    mocks.error = { info: { detail: "Kick failed" } };

    renderDialog({});

    const select = screen.getByLabelText("Member") as HTMLSelectElement;
    fireEvent.change(select, { target: { value: "member1" } });
    fireEvent.submit(screen.getByTestId("kick-form"));

    expect(screen.getByText("Kick failed")).toBeVisible();
  });
});
