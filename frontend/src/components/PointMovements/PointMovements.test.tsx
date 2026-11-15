import { render, screen } from "@testing-library/react";
import { describe, expect, test, vi } from "vitest";

import { formatDateTime } from "@/config/date";

import { PointMovements } from "./PointMovements";

const mocks = vi.hoisted(() => ({
  movements: vi.fn(),
  balance: vi.fn(),
}));

vi.mock("@/api/model", () => ({
  useGetMovements: mocks.movements,
  useGetBalance: mocks.balance,
}));

const renderMovements = () => render(<PointMovements groupId={1} />);

describe("PointMovements", () => {
  test("shows the group balance and upcoming expirations", () => {
    const nextExpiration = "2026-12-31T10:00:00";
    const laterExpiration = "2027-01-15T10:00:00";

    mocks.balance.mockReturnValue({
      data: {
        data: {
          groupBalance: 30,
          expiringSoonPoints: 10,
          nextExpirationDate: nextExpiration,
          nextExpirationPoints: 10,
          upcomingExpirations: [
            { expiresAt: nextExpiration, amount: 10 },
            { expiresAt: laterExpiration, amount: 20 },
          ],
        },
      },
      isError: false,
      isLoading: false,
    });
    mocks.movements.mockReturnValue({
      data: {
        data: [
          {
            id: 1,
            type: "TASK",
            reason: "Task approved",
            description: "Clean kitchen",
            amount: 10,
            createdAt: "2026-12-01T10:00:00",
            expiresAt: nextExpiration,
          },
        ],
      },
      isError: false,
      isLoading: false,
    });

    renderMovements();

    expect(screen.getByRole("heading", { name: "Balance and expirations" })).toBeVisible();
    expect(screen.getByText(/Your balance in this group is/)).toHaveTextContent("30 pts");
    expect(screen.getByText(/expire soon/)).toHaveTextContent("10 pts");
    expect(screen.getByRole("heading", { name: "Upcoming expirations" })).toBeVisible();
    expect(screen.getAllByText(formatDateTime(nextExpiration)).length).toBeGreaterThan(0);
    expect(screen.getByText(formatDateTime(laterExpiration))).toBeVisible();
    expect(screen.getByText("Task approved")).toBeVisible();
    expect(screen.getByText(/Expires/)).toBeVisible();
  });

  test("shows a message when no points are expiring soon", () => {
    mocks.balance.mockReturnValue({
      data: {
        data: {
          groupBalance: 5,
          expiringSoonPoints: 0,
          nextExpirationDate: null,
          nextExpirationPoints: 0,
          upcomingExpirations: [],
        },
      },
      isError: false,
      isLoading: false,
    });
    mocks.movements.mockReturnValue({ data: { data: [] }, isError: false, isLoading: false });

    renderMovements();

    expect(screen.getByText("No points are expiring soon.")).toBeVisible();
    expect(screen.queryByRole("heading", { name: "Upcoming expirations" })).not.toBeInTheDocument();
  });
});
