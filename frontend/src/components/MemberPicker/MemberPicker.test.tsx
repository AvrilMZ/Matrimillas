import { fireEvent, render, screen, within } from "@testing-library/react";
import { useState } from "react";
import { describe, expect, test, vi } from "vitest";

import { MemberPicker } from "./MemberPicker";
import type { MemberOption } from "./memberOptions";

const MEMBERS: MemberOption[] = [
  { username: "alice", displayName: "Alice Liddell" },
  { username: "bob", displayName: "Bob Builder" },
  { username: "carol", displayName: "Carol Danvers" },
];

// Wrapper controlado: MemberPicker no guarda la selección, la recibe por props.
const ControlledPicker = ({
  initial = [],
  maxSelected,
  allowExceedingMax,
  onChange = () => {},
}: {
  initial?: string[];
  maxSelected?: number;
  allowExceedingMax?: boolean;
  onChange?: (usernames: string[]) => void;
}) => {
  const [selected, setSelected] = useState(initial);
  return (
    <MemberPicker
      ariaLabel="Participants"
      members={MEMBERS}
      selected={selected}
      maxSelected={maxSelected}
      allowExceedingMax={allowExceedingMax}
      onChange={(next) => {
        onChange(next);
        setSelected(next);
      }}
    />
  );
};

const openPicker = () => fireEvent.click(screen.getByRole("button", { name: "Participants" }));
const option = (name: RegExp) => screen.getByRole("option", { name });
const visibleUsernames = () =>
  within(screen.getByRole("listbox")).queryAllByRole("option").map((item) => item.textContent);

describe("MemberPicker", () => {
  test("shows each member with avatar initial, username and display name", () => {
    render(<ControlledPicker />);
    openPicker();

    const alice = option(/alice/);
    expect(alice).toHaveTextContent("A");
    expect(alice).toHaveTextContent("alice");
    expect(alice).toHaveTextContent("Alice Liddell");
  });

  test("filters by username and by display name", () => {
    render(<ControlledPicker />);
    openPicker();
    const search = screen.getByRole("combobox", { name: "Filter members" });

    fireEvent.change(search, { target: { value: "car" } });
    expect(visibleUsernames()).toHaveLength(1);
    expect(option(/carol/)).toBeVisible();

    fireEvent.change(search, { target: { value: "builder" } });
    expect(visibleUsernames()).toHaveLength(1);
    expect(option(/bob/)).toBeVisible();

    fireEvent.change(search, { target: { value: "zzz" } });
    expect(screen.queryAllByRole("option")).toHaveLength(0);
    expect(screen.getByText("No members match your search.")).toBeVisible();
  });

  test("selects and deselects members with a click", () => {
    const onChange = vi.fn();
    render(<ControlledPicker onChange={onChange} />);
    openPicker();

    fireEvent.click(option(/bob/));
    expect(onChange).toHaveBeenLastCalledWith(["bob"]);
    expect(option(/bob/)).toHaveAttribute("aria-selected", "true");

    fireEvent.click(option(/alice/));
    expect(onChange).toHaveBeenLastCalledWith(["bob", "alice"]);

    fireEvent.click(option(/bob/));
    expect(onChange).toHaveBeenLastCalledWith(["alice"]);
    expect(option(/bob/)).toHaveAttribute("aria-selected", "false");
  });

  test("lists selected members first and clears the selection", () => {
    const onChange = vi.fn();
    render(<ControlledPicker initial={["carol"]} onChange={onChange} />);
    openPicker();

    expect(visibleUsernames()[0]).toContain("carol");
    expect(option(/carol/)).toHaveAttribute("aria-selected", "true");

    fireEvent.click(screen.getByRole("button", { name: "Clear" }));
    expect(onChange).toHaveBeenLastCalledWith([]);
    expect(screen.queryByRole("button", { name: "Clear" })).not.toBeInTheDocument();
  });

  test("respects the maximum and shows how many people can still be assigned", () => {
    const onChange = vi.fn();
    render(<ControlledPicker maxSelected={2} onChange={onChange} />);
    openPicker();

    expect(screen.getByText("Assign up to 2 people")).toBeVisible();
    fireEvent.click(option(/alice/));
    expect(screen.getByText("Assign up to 1 person")).toBeVisible();
    fireEvent.click(option(/bob/));
    expect(screen.getByText("No spots left")).toBeVisible();

    expect(option(/carol/)).toHaveAttribute("aria-disabled", "true");
    fireEvent.click(option(/carol/));
    expect(onChange).toHaveBeenLastCalledWith(["alice", "bob"]);

    // Deseleccionar sigue permitido y libera un lugar.
    fireEvent.click(option(/alice/));
    expect(onChange).toHaveBeenLastCalledWith(["bob"]);
    expect(option(/carol/)).toHaveAttribute("aria-disabled", "false");
  });

  test("lets the selection go over the maximum when allowExceedingMax is set", () => {
    const onChange = vi.fn();
    render(<ControlledPicker maxSelected={1} allowExceedingMax onChange={onChange} />);
    openPicker();

    fireEvent.click(option(/alice/));
    fireEvent.click(option(/bob/));
    expect(onChange).toHaveBeenLastCalledWith(["alice", "bob"]);
  });

  test("closes with Escape and with a click outside", () => {
    render(
      <>
        <ControlledPicker />
        <p>Outside</p>
      </>,
    );

    openPicker();
    fireEvent.keyDown(screen.getByRole("combobox", { name: "Filter members" }), { key: "Escape" });
    expect(screen.queryByRole("listbox")).not.toBeInTheDocument();

    openPicker();
    fireEvent.mouseDown(screen.getByText("Outside"));
    expect(screen.queryByRole("listbox")).not.toBeInTheDocument();
  });
});
