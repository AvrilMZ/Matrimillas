import { useId } from "react";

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

export const NumberField = ({ label }: { label: string }) => {
  return <FieldWithType type="number" label={label} />;
};

export const FileField = ({ label, accept }: { label: string; accept?: string }) => {
  const id = useId();
  const field = useFieldContext<File | undefined>();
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
          aria-required="true"
          className={styles.input}
          onBlur={field.handleBlur}
          onChange={(e) => field.handleChange(e.target.files?.[0])}
        />
        {showErrors && <ErrorContainer errors={errors} />}
      </div>
    </>
  );
};

export const SelectField = ({
  label,
  options,
}: {
  label: string;
  options: Array<{ value: string; label: string }>;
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

const FieldWithType = ({ label, type }: { label: string; type: string }) => {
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
          onBlur={field.handleBlur}
          onChange={(e) => field.handleChange(e.target.value)}
        />
        {showErrors && <ErrorContainer errors={errors} />}
      </div>
    </>
  );
};
