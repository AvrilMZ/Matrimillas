import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, test, vi } from "vitest";

import { PointsValiditySettings } from "./PointsValiditySettings";

type MutationState = { isPending: boolean; isError: boolean; error: unknown };

const mocks = vi.hoisted(() => ({
  mutate: vi.fn(),
  group: vi.fn((): { data?: { data: { pointsValidityDays?: number | null } } } => ({
    data: { data: { pointsValidityDays: null } },
  })),
  mutationState: vi.fn((): MutationState => ({ isPending: false, isError: false, error: null })),
}));

vi.mock("@/api/model", () => ({
  getGetGroupByIdQueryKey: (groupId: number) => [`/groups/${groupId}`],
  useGetGroupById: mocks.group,
  useChangePointsValidity: () => ({ mutate: mocks.mutate, ...mocks.mutationState() }),
}));

const renderSettings = () =>
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <PointsValiditySettings groupId={7} />
    </QueryClientProvider>,
  );

const withValidity = (pointsValidityDays: number | null | undefined) =>
  mocks.group.mockReturnValue({ data: { data: { pointsValidityDays } } });

describe("PointsValiditySettings", () => {
  beforeEach(() => {
    mocks.mutate.mockReset();
    mocks.mutationState.mockReturnValue({ isPending: false, isError: false, error: null });
  });

  test("shows the group's own validity", () => {
    withValidity(30);
    renderSettings();

    expect(screen.getByRole("heading", { name: "Points validity" })).toBeVisible();
    expect(screen.getByText(/Points expire after/)).toHaveTextContent("Points expire after 30 days");
    expect(screen.getByRole("button", { name: "Use default" })).toBeVisible();
  });

  test.each([null, undefined])("shows the default validity when pointsValidityDays is %s", (value) => {
    withValidity(value);
    renderSettings();

    expect(screen.getByText("Using the default validity")).toBeVisible();
    expect(screen.queryByRole("button", { name: "Use default" })).not.toBeInTheDocument();
  });

  test("saves a new validity", () => {
    withValidity(null);
    renderSettings();

    const input = screen.getByLabelText("New points validity in days");
    expect(input).toHaveAttribute("min", "1");
    fireEvent.change(input, { target: { value: "45" } });
    fireEvent.click(screen.getByRole("button", { name: "Save" }));

    expect(mocks.mutate).toHaveBeenCalledWith({ groupId: 7, data: { pointsValidityDays: 45 } });
  });

  test("'Use default' sends a body without pointsValidityDays", () => {
    withValidity(30);
    renderSettings();

    fireEvent.click(screen.getByRole("button", { name: "Use default" }));

    expect(mocks.mutate).toHaveBeenCalledTimes(1);
    const [{ groupId, data }] = mocks.mutate.mock.calls[0];
    expect(groupId).toBe(7);
    expect(data).toEqual({});
    expect(data).not.toHaveProperty("pointsValidityDays");
  });

  test("shows the backend error message", () => {
    withValidity(30);
    mocks.mutationState.mockReturnValue({
      isPending: false,
      isError: true,
      error: { info: { detail: "Only the group admin can change the points validity" } },
    });
    renderSettings();

    expect(screen.getByRole("alert")).toHaveTextContent("Only the group admin can change the points validity");
  });
});
