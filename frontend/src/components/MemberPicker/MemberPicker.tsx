import { type KeyboardEvent, useEffect, useId, useRef, useState } from "react";

import { type MemberOption, matchesMember } from "./memberOptions";
import styles from "./MemberPicker.module.css";

type MemberPickerProps = {
  /** id del botón que abre el popover, para asociarle un <label htmlFor>. */
  id?: string;
  ariaLabel?: string;
  members: MemberOption[];
  selected: string[];
  onChange: (usernames: string[]) => void;
  /** Cantidad total de miembros que se pueden tener seleccionados. Sin valor = sin límite. */
  maxSelected?: number;
  /** Si es true, el máximo es informativo y se puede seleccionar por encima de él. */
  allowExceedingMax?: boolean;
  /** Cierra el popover después de cada selección (útil para asignar de a uno). */
  closeOnSelect?: boolean;
  disabled?: boolean;
  placeholder?: string;
  emptyMessage?: string;
};

const people = (count: number) => `${count} ${count === 1 ? "person" : "people"}`;

const getHeader = (remaining: number | undefined, allowExceedingMax: boolean) => {
  if (remaining === undefined) return "Assign people";
  if (remaining > 0) return `Assign up to ${people(remaining)}`;
  return allowExceedingMax ? "Participant limit reached" : "No spots left";
};

const Avatar = ({ username }: { username: string }) => (
  <span className={styles.avatar} aria-hidden="true">
    {username.charAt(0).toUpperCase()}
  </span>
);

export const MemberPicker = ({
  id,
  ariaLabel,
  members,
  selected,
  onChange,
  maxSelected,
  allowExceedingMax = false,
  closeOnSelect = false,
  disabled = false,
  placeholder = "Select members",
  emptyMessage = "No members to show.",
}: MemberPickerProps) => {
  const generatedId = useId();
  const triggerId = id ?? `${generatedId}-trigger`;
  const listboxId = `${generatedId}-listbox`;
  const rootRef = useRef<HTMLDivElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);

  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState("");
  const [activeIndex, setActiveIndex] = useState(0);
  // Los seleccionados al abrir quedan fijos arriba: así las opciones no saltan mientras se hace clic.
  const [pinned, setPinned] = useState<string[]>([]);

  const remaining = maxSelected === undefined ? undefined : Math.max(0, maxSelected - selected.length);
  const limitReached = remaining === 0 && !allowExceedingMax;
  const header = getHeader(remaining, allowExceedingMax);

  const ordered = [
    ...members.filter((member) => pinned.includes(member.username)),
    ...members.filter((member) => !pinned.includes(member.username)),
  ];
  const visible = ordered.filter((member) => matchesMember(member, query));
  const selectedMembers = members.filter((member) => selected.includes(member.username));

  const openPicker = () => {
    setPinned(selected);
    setQuery("");
    setActiveIndex(0);
    setOpen(true);
  };

  const closePicker = ({ restoreFocus = false } = {}) => {
    setOpen(false);
    if (restoreFocus) triggerRef.current?.focus();
  };

  useEffect(() => {
    if (!open) return;
    const handlePointerDown = (event: MouseEvent) => {
      if (!rootRef.current?.contains(event.target as Node)) setOpen(false);
    };
    document.addEventListener("mousedown", handlePointerDown);
    return () => document.removeEventListener("mousedown", handlePointerDown);
  }, [open]);

  const isSelected = (username: string) => selected.includes(username);
  const isOptionDisabled = (username: string) => !isSelected(username) && limitReached;

  const toggle = (username: string) => {
    if (isSelected(username)) {
      onChange(selected.filter((value) => value !== username));
    } else {
      if (limitReached) return;
      onChange([...selected, username]);
    }
    if (closeOnSelect) closePicker({ restoreFocus: true });
  };

  const handleRootKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    if (event.key === "Escape" && open) {
      // Evita que un <dialog> contenedor también se cierre con el mismo Escape.
      event.preventDefault();
      event.stopPropagation();
      closePicker({ restoreFocus: true });
    }
  };

  const handleSearchKeyDown = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key === "ArrowDown") {
      event.preventDefault();
      setActiveIndex((index) => Math.min(index + 1, visible.length - 1));
    } else if (event.key === "ArrowUp") {
      event.preventDefault();
      setActiveIndex((index) => Math.max(index - 1, 0));
    } else if (event.key === "Enter") {
      // Nunca enviar el formulario contenedor desde el buscador.
      event.preventDefault();
      const member = visible[activeIndex];
      if (member) toggle(member.username);
    }
  };

  const optionId = (index: number) => `${generatedId}-option-${index}`;
  const activeMember = visible[activeIndex];

  return (
    <div className={styles.picker} ref={rootRef} onKeyDown={handleRootKeyDown}>
      <button
        ref={triggerRef}
        id={triggerId}
        type="button"
        className={styles.trigger}
        aria-label={ariaLabel}
        aria-haspopup="listbox"
        aria-expanded={open}
        disabled={disabled}
        onClick={() => (open ? closePicker() : openPicker())}
      >
        {selectedMembers.length === 0 ? (
          <span className={styles.placeholder}>{placeholder}</span>
        ) : (
          <span className={styles.chips}>
            {selectedMembers.map((member) => (
              <span key={member.username} className={styles.chip}>
                <Avatar username={member.username} />
                {member.username}
              </span>
            ))}
          </span>
        )}
        <span className={styles.caret} aria-hidden="true" />
      </button>

      {open && (
        <div className={styles.popover} role="dialog" aria-label={header}>
          <div className={styles.header}>{header}</div>
          <div className={styles.searchRow}>
            <input
              className={styles.search}
              type="text"
              role="combobox"
              aria-label="Filter members"
              aria-expanded="true"
              aria-controls={listboxId}
              aria-autocomplete="list"
              aria-activedescendant={activeMember ? optionId(activeIndex) : undefined}
              placeholder="Filter members"
              autoComplete="off"
              autoFocus
              value={query}
              onChange={(event) => {
                setQuery(event.target.value);
                setActiveIndex(0);
              }}
              onKeyDown={handleSearchKeyDown}
            />
          </div>
          {limitReached && <p className={styles.notice}>Deselect someone to pick another member.</p>}
          {allowExceedingMax && remaining === 0 && (
            <p className={styles.notice}>Selecting more members will raise the maximum participants.</p>
          )}

          <ul className={styles.list} id={listboxId} role="listbox" aria-label="Members" aria-multiselectable={!closeOnSelect}>
            {visible.map((member, index) => {
              const checked = isSelected(member.username);
              const optionDisabled = isOptionDisabled(member.username);
              return (
                <li
                  key={member.username}
                  id={optionId(index)}
                  role="option"
                  aria-selected={checked}
                  aria-disabled={optionDisabled}
                  data-active={index === activeIndex}
                  className={styles.option}
                  // Mantiene el foco en el buscador al hacer clic en una opción.
                  onMouseDown={(event) => event.preventDefault()}
                  onMouseEnter={() => setActiveIndex(index)}
                  onClick={() => !optionDisabled && toggle(member.username)}
                >
                  <span className={styles.check} aria-hidden="true">
                    {checked ? "✓" : ""}
                  </span>
                  <Avatar username={member.username} />
                  <span className={styles.identity}>
                    <span className={styles.username}>{member.username}</span>
                    {member.displayName && <span className={styles.displayName}>{member.displayName}</span>}
                  </span>
                </li>
              );
            })}
          </ul>
          {visible.length === 0 && (
            <p className={styles.empty}>{members.length === 0 ? emptyMessage : "No members match your search."}</p>
          )}

          {selected.length > 0 && (
            <button type="button" className={styles.clear} onClick={() => onChange([])}>
              Clear
            </button>
          )}
        </div>
      )}
    </div>
  );
};
