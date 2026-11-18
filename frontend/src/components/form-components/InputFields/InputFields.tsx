import { type KeyboardEvent, useId } from "react";

import { ErrorContainer } from "@/components/form-components/ErrorContainer/ErrorContainer";
import { useFieldContext } from "@/config/form-context";

import styles from "./InputFields.module.css";

export const TextField = ({ label }: { label: string }) => {
  return <FieldWithType type="text" label={label} />;
};

export const PasswordField = ({ label }: { label: string }) => {
  return <FieldWithType type="password" label={label} />;
};

export const DateField = ({ label }: { label: string }) => {
  return <FieldWithType type="date" label={label} />;
};

const formatMonthDay = (rawValue: string) => {
  const digits = rawValue.replace(/\D/g, "");
  // Si pegan una fecha ISO completa, descartamos el año en vez de cortarlo.
  const monthDayDigits = digits.length === 8 ? digits.slice(4) : digits.slice(0, 4);
  return monthDayDigits.length > 2 ? `${monthDayDigits.slice(0, 2)}-${monthDayDigits.slice(2)}` : monthDayDigits;
};

export const MonthDayField = ({ label }: { label: string }) => {
  return (
    <FieldWithType
      type="text"
      label={label}
      placeholder="MM-DD"
      inputMode="numeric"
      autoComplete="off"
      formatValue={formatMonthDay}
    />
  );
};

const NON_NEGATIVE_BLOCKED_KEYS = ["-", "+", "e", "E", "."];

const blockNonNegativeKeys = (event: KeyboardEvent<HTMLInputElement>) => {
  if (NON_NEGATIVE_BLOCKED_KEYS.includes(event.key)) {
    event.preventDefault();
  }
};

export const NumberField = ({ label, min }: { label: string; min?: number }) => {
  const nonNegative = min !== undefined && min >= 0;
  return (
    <FieldWithType
      type="number"
      label={label}
      min={min}
      step={nonNegative ? 1 : undefined}
      onKeyDown={nonNegative ? blockNonNegativeKeys : undefined}
    />
  );
};

export const FileField = ({ label, accept, multiple = false }: { label: string; accept?: string; multiple?: boolean }) => {
  const id = useId();
  const field = useFieldContext<File | File[] | undefined>();
  const { isTouched, errors } = field.state.meta;
  const showErrors = isTouched || field.form.state.submissionAttempts > 0;

  return (
    <>
      <label htmlFor={id} className={styles.label}>
        {label}
      </label>
      <div className={styles.dataContainer}>
        <input
          id={id}
          name={field.name}
          type="file"
          accept={accept}
          multiple={multiple}
          aria-required="true"
          className={styles.input}
          onBlur={field.handleBlur}
          onChange={(e) => field.handleChange(multiple ? Array.from(e.target.files ?? []) : e.target.files?.[0])}
        />
        {showErrors && <ErrorContainer errors={errors} />}
      </div>
    </>
  );
};

export const CheckboxField = ({
                                label,
                                description,
                                disabled = false,
                                onChange,
                              }: {
  label: string;
  description?: string;
  disabled?: boolean;
  onChange?: (checked: boolean) => void;
}) => {
  const id = useId();
  const field = useFieldContext<boolean>();
  const { isTouched, errors } = field.state.meta;
  const showErrors = isTouched || field.form.state.submissionAttempts > 0;
  const checked = Boolean(field.state.value);

  return (
      <>
        {/* Celda vacía: mantiene la grilla de 2 columnas (label | contenido) */}
        <span aria-hidden="true" />
        <div className={styles.dataContainer}>
          <label htmlFor={id} className={styles.checkboxOption}>
            <input
                id={id}
                type="checkbox"
                name={field.name}
                checked={checked}
                disabled={disabled}
                onBlur={field.handleBlur}
                onChange={(event) => {
                  const next = event.target.checked;
                  onChange?.(next);
                  field.handleChange(next);
                }}
            />
            <span>{label}</span>
          </label>
          {description && <p className={styles.description}>{description}</p>}
          {showErrors && <ErrorContainer errors={errors} />}
        </div>
      </>
  );
};

export const CheckboxGroupField = ({
  label,
  options,
  description,
  disabled = false,
  onChange,
}: {
  label: string;
  options: Array<{ value: string; label: string }>;
  description?: string;
  disabled?: boolean;
  onChange?: (values: string[]) => void;
}) => {
  const id = useId();
  const field = useFieldContext<string[]>();
  const { isTouched, errors } = field.state.meta;
  const showErrors = isTouched || field.form.state.submissionAttempts > 0;
  const selected = field.state.value ?? [];

  return (
    <>
      <span id={id} className={styles.label}>
        {label}
      </span>
      <div className={styles.dataContainer} role="group" aria-labelledby={id}>
        {description && <p className={styles.description}>{description}</p>}
        <div className={styles.checkboxOptions}>
          {options.map((option) => (
            <label key={option.value} className={styles.checkboxOption}>
              <input
                type="checkbox"
                name={field.name}
                value={option.value}
                checked={selected.includes(option.value)}
                disabled={disabled}
                onBlur={field.handleBlur}
                onChange={(event) => {
                  const next = event.target.checked
                    ? [...selected, option.value]
                    : selected.filter((value) => value !== option.value);
                  onChange?.(next);
                  field.handleChange(next);
                }}
              />
              <span>{option.label}</span>
            </label>
          ))}
        </div>
        {showErrors && <ErrorContainer errors={errors} />}
      </div>
    </>
  );
};

export const SelectField = ({
  label,
  options,
  disabled = false,
}: {
  label: string;
  options: Array<{ value: string; label: string }>;
  disabled?: boolean;
}) => {
  const id = useId();
  const field = useFieldContext<string>();
  const { isTouched, errors } = field.state.meta;
  const showErrors = isTouched || field.form.state.submissionAttempts > 0;

  return (
    <>
      <label htmlFor={id} className={styles.label}>
        {label}
      </label>
      <div className={styles.dataContainer}>
        <select
          id={id}
          name={field.name}
          value={field.state.value}
          className={styles.input}
          disabled={disabled}
          onBlur={field.handleBlur}
          onChange={(e) => field.handleChange(e.target.value)}
        >
          {options.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
        {showErrors && <ErrorContainer errors={errors} />}
      </div>
    </>
  );
};

type FieldWithTypeProps = {
  label: string;
  type: string;
  placeholder?: string;
  pattern?: string;
  maxLength?: number;
  min?: number;
  step?: number;
  inputMode?: "numeric";
  autoComplete?: string;
  formatValue?: (value: string) => string;
  onKeyDown?: (event: KeyboardEvent<HTMLInputElement>) => void;
};

const FieldWithType = ({
  label,
  type,
  placeholder,
  pattern,
  maxLength,
  min,
  step,
  inputMode,
  autoComplete,
  formatValue,
  onKeyDown,
}: FieldWithTypeProps) => {
  const id = useId();
  const field = useFieldContext<string>();
  const { isTouched, errors } = field.state.meta;
  const showErrors = isTouched || field.form.state.submissionAttempts > 0;
  return (
    <>
      <label htmlFor={id} className={styles.label}>
        {label}
      </label>
      <div className={styles.dataContainer}>
        <input
          id={id}
          name={field.name}
          value={field.state.value}
          className={styles.input}
          type={type}
          placeholder={placeholder}
          pattern={pattern}
          maxLength={maxLength}
          min={min}
          step={step}
          inputMode={inputMode}
          autoComplete={autoComplete}
          onKeyDown={onKeyDown}
          onBlur={field.handleBlur}
          onChange={(e) => field.handleChange(formatValue ? formatValue(e.target.value) : e.target.value)}
        />
        {showErrors && <ErrorContainer errors={errors} />}
      </div>
    </>
  );
};
