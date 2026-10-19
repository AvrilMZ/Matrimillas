import { render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";

import { ForgotPassword } from "./ForgotPassword";

describe("ForgotPassword", () => {
  test("renders the heading and a link back to log in", async () => {
    render(<ForgotPassword onSubmit={() => {}} submitError={null} />);

    expect(await screen.findByRole("heading", { name: "Forgot password" })).toBeVisible();
    expect(screen.getByRole("link", { name: "Log in" })).toHaveAttribute("href", "/login");
  });
});
