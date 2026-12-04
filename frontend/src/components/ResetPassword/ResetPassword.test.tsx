import { render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";

import { ResetPassword } from "./ResetPassword";

describe("ResetPassword", () => {
  test("renders the heading and two password fields", async () => {
    const { container } = render(<ResetPassword onSubmit={() => {}} submitError={null} />);

    expect(await screen.findByRole("heading", { name: "Reset password" })).toBeVisible();
    expect(container.querySelectorAll('input[type="password"]')).toHaveLength(2);
  });
});
