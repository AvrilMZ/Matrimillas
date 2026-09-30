import { render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";

import { Login } from "./Login";

describe("Brand Detail", () => {
  test("Renders name", async () => {
    render(<Login onSubmit={(_) => {}} submitError={null} />);

    expect(await screen.findByText("Log In")).toBeVisible();
  });
});
