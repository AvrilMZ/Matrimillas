import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";

import { useAppForm } from "@/config/use-app-form";

const NumberFieldHarness = ({ min }: { min?: number }) => {
  const form = useAppForm({ defaultValues: { amount: "" } });
  return <form.AppField name="amount" children={(field) => <field.NumberField label="Amount:" min={min} />} />;
};

describe("NumberField", () => {
  test.each(["-", "+", "e", "E", "."])("blocks the %s key when min is non-negative", (key) => {
    render(<NumberFieldHarness min={1} />);
    const input = screen.getByLabelText("Amount:");

    // fireEvent returns false when the handler called preventDefault.
    expect(fireEvent.keyDown(input, { key })).toBe(false);
  });

  test("allows digits and uses integer steps when min is non-negative", () => {
    render(<NumberFieldHarness min={1} />);
    const input = screen.getByLabelText("Amount:");

    expect(fireEvent.keyDown(input, { key: "5" })).toBe(true);
    expect(input).toHaveAttribute("min", "1");
    expect(input).toHaveAttribute("step", "1");
  });

  test("allows typing a minus sign when min is not set", () => {
    render(<NumberFieldHarness />);
    const input = screen.getByLabelText("Amount:");

    expect(fireEvent.keyDown(input, { key: "-" })).toBe(true);
    expect(input).not.toHaveAttribute("step");
    expect(input).not.toHaveAttribute("min");
  });
});
