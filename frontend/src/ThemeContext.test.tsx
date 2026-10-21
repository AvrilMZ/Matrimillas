import { fireEvent, render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, test, vi } from "vitest";

import { ThemeProvider, getTheme, setTheme, useTheme } from "./ThemeContext";
import { ThemeToggle } from "./components/ThemeToggle/ThemeToggle";

describe("ThemeContext", () => {
  beforeEach(() => {
    localStorage.clear();
    setTheme("dark");
  });

  test("setTheme updates the data-theme attribute and persists the choice", () => {
    setTheme("light");

    expect(getTheme()).toBe("light");
    expect(document.documentElement.dataset.theme).toBe("light");
    expect(localStorage.getItem("theme")).toBe("light");

    setTheme("dark");

    expect(getTheme()).toBe("dark");
    expect(document.documentElement.dataset.theme).toBe("dark");
    expect(localStorage.getItem("theme")).toBe("dark");
  });

  test("useTheme throws when used outside of ThemeProvider", () => {
    const Orphan = () => {
      useTheme();
      return null;
    };

    expect(() => render(<Orphan />)).toThrow(/wrapped in ThemeProvider/);
  });

  test("reads a persisted theme from localStorage when the module initializes", async () => {
    vi.resetModules();
    localStorage.setItem("theme", "light");

    const fresh = await import("./ThemeContext");

    expect(fresh.getTheme()).toBe("light");
    expect(document.documentElement.dataset.theme).toBe("light");
  });
});

describe("ThemeToggle", () => {
  beforeEach(() => {
    localStorage.clear();
    setTheme("dark");
  });

  test("toggles from dark to light on click", () => {
    render(
        <ThemeProvider>
          <ThemeToggle />
        </ThemeProvider>,
    );

    const button = screen.getByRole("button", { name: "Switch to light mode" });
    expect(document.documentElement.dataset.theme).toBe("dark");

    fireEvent.click(button);

    expect(getTheme()).toBe("light");
    expect(document.documentElement.dataset.theme).toBe("light");
    expect(localStorage.getItem("theme")).toBe("light");
    expect(screen.getByRole("button", { name: "Switch to dark mode" })).toBeVisible();
  });
});
