import React from "react";

import { ErrorContainer } from "@/components/form-components/ErrorContainer/ErrorContainer";
import { SubmitButton } from "@/components/form-components/SubmitButton/SubmitButton";
import { useFormContext } from "@/config/form-context";

import styles from "./FormContainer.module.css";

export const FormContainer = ({
  extraError,
  submitLabel,
  children,
}: React.PropsWithChildren<{ extraError: Error | null; submitLabel?: string }>) => {
  const form = useFormContext();

  return (
    <form
      className={styles.form}
      onSubmit={(e) => {
        e.stopPropagation();
        e.preventDefault();
        form.handleSubmit();
      }}
    >
      {children}
      <form.Subscribe
        selector={(state) => {
          // Solo mostrar errores a nivel formulario si ya se intentó enviar al menos una vez
          if (state.submissionAttempts === 0) return [];
          const fieldMetaMap = (state.fieldMeta ?? {}) as Record<string, { errors?: unknown[] } | undefined>;
          const hasFieldErrors = Object.values(fieldMetaMap).some(
            (meta) => (meta?.errors?.length ?? 0) > 0,
          );
          return hasFieldErrors ? [] : state.errors;
        }}
        children={(errors) =>
          errors.length > 0 ? <ErrorContainer errors={errors as Array<{ message: string }>} /> : null
        }
      />
      {extraError && <ErrorContainer errors={[extraError]} />}
      <SubmitButton label={submitLabel} />
    </form>
  );
};
