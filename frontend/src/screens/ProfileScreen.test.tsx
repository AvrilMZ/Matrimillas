import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen } from "@testing-library/react";
import type { PropsWithChildren } from "react";
import { beforeEach, describe, expect, test, vi } from "vitest";

import { ProfileScreen } from "./ProfileScreen";

const mocks = vi.hoisted(() => ({
  mutate: vi.fn(),
  reset: vi.fn(),
  setToken: vi.fn(),
  navigate: vi.fn(),
  isPending: false,
  isError: false,
  error: null as unknown,
}));

vi.mock("@/api/model", () => ({
  useGetUser: () => ({
    data: {
      data: {
        username: "ana",
        displayName: "Ana",
        email: "ana@example.com",
        birthDate: "2000-05-17",
      },
    },
  }),
  useDeleteUser: () => ({
    mutate: mocks.mutate,
    isPending: mocks.isPending,
    isError: mocks.isError,
    error: mocks.error,
    reset: mocks.reset,
  }),
}));

vi.mock("@/TokenContext", () => ({
  useToken: () => [{ state: "LOGGED_IN" }, mocks.setToken],
}));

vi.mock("wouter", () => ({
  useLocation: () => [null, mocks.navigate],
}));

vi.mock("@/components/CommonLayout/CommonLayout", () => ({
  CommonLayout: ({ children }: PropsWithChildren) => <div>{children}</div>,
}));

const renderScreen = () => {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false } } });

  return {
    queryClient,
    ...render(
      <QueryClientProvider client={queryClient}>
        <ProfileScreen />
      </QueryClientProvider>,
    ),
  };
};

const openDeleteDialog = () => {
  fireEvent.click(screen.getByRole("button", { name: "Delete account" }));
};

describe("ProfileScreen account deletion", () => {
  beforeEach(() => {
    mocks.mutate.mockReset();
    mocks.reset.mockReset();
    mocks.setToken.mockReset();
    mocks.navigate.mockReset();
    mocks.isPending = false;
    mocks.isError = false;
    mocks.error = null;
  });

  test("confirms deletion, clears cached data, and signs the user out", () => {
    mocks.mutate.mockImplementation((_variables: unknown, options?: { onSuccess?: () => void }) => {
      options?.onSuccess?.();
    });
    const { queryClient } = renderScreen();
    queryClient.setQueryData(["cached-user"], { username: "ana" });

    openDeleteDialog();

    const confirmButton = screen.getByRole("button", { name: "Delete my account" });
    expect(confirmButton).toBeDisabled();

    fireEvent.change(screen.getByLabelText("Type your username to confirm"), {
      target: { value: "ana" },
    });
    fireEvent.click(confirmButton);

    expect(mocks.mutate).toHaveBeenCalledTimes(1);
    expect(queryClient.getQueryData(["cached-user"])).toBeUndefined();
    expect(mocks.setToken).toHaveBeenCalledWith({ state: "LOGGED_OUT" });
    expect(mocks.navigate).toHaveBeenCalledWith("/login");
  });

  test("shows the backend conflict when the user administers a group", () => {
    const errorMessage =
      "You must transfer ownership or dissolve the groups you administer before deleting your account";
    mocks.isError = true;
    mocks.error = { info: { detail: errorMessage } };

    renderScreen();
    openDeleteDialog();

    expect(screen.getByRole("alert")).toHaveTextContent(errorMessage);
    expect(screen.getByRole("button", { name: "Delete my account" })).toBeDisabled();
  });

  test("clears a previous deletion error when the username changes", () => {
    mocks.isError = true;
    mocks.error = { info: { detail: "Deletion failed" } };

    renderScreen();
    openDeleteDialog();
    fireEvent.change(screen.getByLabelText("Type your username to confirm"), {
      target: { value: "a" },
    });

    expect(mocks.reset).toHaveBeenCalled();
  });
});
