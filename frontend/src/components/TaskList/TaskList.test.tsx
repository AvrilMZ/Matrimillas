import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, test, vi } from "vitest";

const mocks = vi.hoisted(() => ({
  tasks: vi.fn(),
  members: vi.fn(),
  user: vi.fn(),
}));

vi.mock("@/api/model", () => ({
  useGetTasksForGroup: mocks.tasks,
  useGetMembers: mocks.members,
  useGetUser: mocks.user,
}));

vi.mock("./TaskItem", () => ({
  TaskItem: ({ task }: { task: { title: string } }) => <li>{task.title}</li>,
}));

import { TaskList } from "./TaskList";

describe("TaskList pagination", () => {
  beforeEach(() => {
    mocks.members.mockReturnValue({ data: { data: [] } });
    mocks.user.mockReturnValue({ data: { data: { username: "me" } } });
    mocks.tasks.mockImplementation((_groupId: number, params: { page?: number; size?: number }) => {
      const page = params.page ?? 0;
      return {
        data: {
          data: {
            content: [{ taskId: page + 1, title: `Task on page ${page}` }],
            page,
            size: params.size,
            totalElements: 40,
            totalPages: 2,
            last: page === 1,
          },
        },
        isPending: false,
        isError: false,
        isFetching: false,
      };
    });
  });

  test("shows page metadata and navigates between pages", () => {
    render(<TaskList groupId={1} />);

    expect(screen.getByText("Task on page 0")).toBeTruthy();
    expect(screen.getByText("Page 1 of 2 · 40 tasks")).toBeTruthy();
    expect((screen.getByRole("button", { name: "Previous" }) as HTMLButtonElement).disabled).toBe(true);

    fireEvent.click(screen.getByRole("button", { name: "Next" }));

    expect(mocks.tasks).toHaveBeenCalledWith(
      1,
      { page: 1, size: 20 },
      expect.objectContaining({ fetcher: expect.any(Function) }),
    );
    expect(screen.getByText("Task on page 1")).toBeTruthy();
    expect(screen.getByText("Page 2 of 2 · 40 tasks")).toBeTruthy();
  });
});
