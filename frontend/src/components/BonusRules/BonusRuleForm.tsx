import { z } from "zod";

import { useCreateBonusRule } from "@/api/model";
import { BonusRuleCreateDTO } from "@/api/schemas";
import { ErrorContainer } from "@/components/form-components/ErrorContainer/ErrorContainer";
import { getApiError } from "@/config/api-error";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./BonusRules.module.css";
import {
  ACTION_OPTIONS,
  BonusAction,
  BonusConditionType,
  CONDITION_DESCRIPTIONS,
  CONDITION_OPTIONS,
} from "./bonus-rule-options";

/**
 * Espeja las validaciones del backend (BonusRuleCreateDTO + BonusRuleService):
 * - `value` positivo (PRODUCT además exige un multiplicador > 0).
 * - `DATE_RANGE` requiere startDate y endDate, y startDate <= endDate.
 */
const bonusRuleFormSchema = z
  .object({
    name: z.string().trim().min(1, "Rule name cannot be blank"),
    action: z.enum(["SUM", "PRODUCT"]),
    value: z
      .string()
      .refine(
        (value) => value.trim() !== "" && Number.isFinite(Number(value)) && Number(value) > 0,
        "Value must be a positive number",
      ),
    conditionType: z.enum(["WEEKEND", "BIRTHDAY", "DATE_RANGE"]),
    startDate: z.string(),
    endDate: z.string(),
  })
  .superRefine((data, ctx) => {
    if (data.conditionType !== "DATE_RANGE") return;

    if (!data.startDate) {
      ctx.addIssue({ code: "custom", path: ["startDate"], message: "Start date is required for a date range rule" });
    }
    if (!data.endDate) {
      ctx.addIssue({ code: "custom", path: ["endDate"], message: "End date is required for a date range rule" });
    }
    if (data.startDate && data.endDate && data.startDate > data.endDate) {
      ctx.addIssue({ code: "custom", path: ["endDate"], message: "End date must be on or after the start date" });
    }
  });

/** Extrae los mensajes de los errores que devuelve TanStack Form. */
const toErrorMessages = (error: unknown): string[] =>
  typeof error === "object" && error !== null && "message" in error && typeof error.message === "string"
    ? [error.message]
    : [];

type BonusRuleFormProps = {
  groupId: number;
  onCancel: () => void;
  onCreated: () => void;
};

export const BonusRuleForm = ({ groupId, onCancel, onCreated }: BonusRuleFormProps) => {
  const createMutation = useCreateBonusRule({
    fetcher: orvalFetcher,
    mutation: { onSuccess: onCreated },
  });

  const formData = useAppForm({
    defaultValues: {
      name: "",
      action: "SUM" as BonusAction,
      value: "",
      conditionType: "WEEKEND" as BonusConditionType,
      startDate: "",
      endDate: "",
    },
    // Solo `onChange`: TanStack Form también ejecuta este validador durante el evento
    // `submit`, así que da feedback inmediato y bloquea el envío de un formulario inválido.
    validators: { onChange: bonusRuleFormSchema },
    onSubmit: async ({ value }) => {
      const payload = {
        name: value.name.trim(),
        action: value.action,
        value: Number(value.value),
        conditionType: value.conditionType,
        ...(value.conditionType === "DATE_RANGE" ? { startDate: value.startDate, endDate: value.endDate } : {}),
      };

      await createMutation.mutateAsync({ groupId, data: BonusRuleCreateDTO.parse(payload) });
    },
  });

  return (
    <formData.AppForm>
      <section className={styles.formCard} aria-label="Create bonus rule">
        <h3 className={styles.formTitle}>New rule</h3>
        <formData.FormContainer extraError={getApiError(createMutation.error)} submitLabel="Create rule">
          <formData.AppField name="name" children={(field) => <field.TextField label="Name:" />} />
          <formData.AppField
            name="conditionType"
            children={(field) => <field.SelectField label="Condition:" options={CONDITION_OPTIONS} />}
          />
          <formData.AppField
            name="action"
            children={(field) => <field.SelectField label="Action:" options={ACTION_OPTIONS} />}
          />
          <formData.AppField name="value" children={(field) => <field.NumberField label="Value:" />} />
          <formData.Subscribe selector={(state) => state.values.conditionType}>
            {(conditionType) => (
              <>
                {/* Las fechas quedan siempre montadas (solo ocultas) para que el esquema
                    pueda asociarles sus errores aunque el usuario nunca las toque. */}
                <div className={conditionType === "DATE_RANGE" ? styles.dateField : styles.dateFieldHidden}>
                  <formData.AppField name="startDate" children={(field) => <field.DateField label="Start date:" />} />
                </div>
                <div className={conditionType === "DATE_RANGE" ? styles.dateField : styles.dateFieldHidden}>
                  <formData.AppField name="endDate" children={(field) => <field.DateField label="End date:" />} />
                </div>
                <p className={styles.hint}>{CONDITION_DESCRIPTIONS[conditionType]}</p>
              </>
            )}
          </formData.Subscribe>
          {/* Cada campo muestra sus errores recién cuando el usuario lo toca, así que
              listamos aparte los que todavía no se ven en ningún lado. */}
          <formData.Subscribe
            selector={(state) =>
              Object.values(state.fieldMeta)
                .filter((meta) => !meta.isTouched && state.submissionAttempts === 0)
                .flatMap((meta) => meta.errors.flatMap(toErrorMessages))
            }
          >
            {(messages) => messages.length > 0 && <ErrorContainer errors={messages.map((message) => ({ message }))} />}
          </formData.Subscribe>
        </formData.FormContainer>
        <button className={styles.cancelButton} type="button" onClick={onCancel}>
          Cancel
        </button>
      </section>
    </formData.AppForm>
  );
};
