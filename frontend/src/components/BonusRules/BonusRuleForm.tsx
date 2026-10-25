import { revalidateLogic } from "@tanstack/react-form";
import { z } from "zod";

import { useCreateBonusRule, useGetCategories } from "@/api/model";
import {
  CreateBirthdayRuleDTO,
  CreateBonusRuleRequest,
  CreateComboRuleDTO,
  CreateDateRuleDTO,
  CreateWeekendRuleDTO,
} from "@/api/schemas";
import { getApiError, getApiErrorMessage } from "@/config/api-error";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./BonusRules.module.css";
import {
  ACTION_OPTIONS,
  BonusAction,
  BonusPeriodicity,
  BonusRuleType,
  PERIODICITY_OPTIONS,
  RULE_TYPE_DESCRIPTIONS,
  RULE_TYPE_OPTIONS,
} from "./bonus-rule-options";

const isRealMonthDay = (value: string) => {
  const [month, day] = value.split("-").map(Number);
  if (!month || !day) return true; // El formato lo valida el esquema generado.

  const daysInMonth = new Date(Date.UTC(2000, month, 0)).getUTCDate();
  return day <= daysInMonth;
};

const nameSchema = CreateBirthdayRuleDTO.shape.name.trim().min(1, "Rule name cannot be blank");
const valueSchema = CreateBirthdayRuleDTO.shape.value.positive("Value must be a positive number");

/** Convierte los valores de los inputs (siempre strings) al tipo numérico del DTO generado. */
const numberInput = (schema: z.ZodNumber, message: string) =>
  z
    .string()
    .trim()
    .min(1, message)
    .refine((value) => Number.isFinite(Number(value)), message)
    .transform(Number)
    .pipe(schema);

const tasksCompletedSchema = CreateComboRuleDTO.shape.tasksCompleted.unwrap();
const taskCategorySchema = CreateComboRuleDTO.shape.taskCategory.trim().min(1, "Category is required for a combo rule");
const monthDaySchema = (schema: z.ZodString, label: string) =>
  schema.refine(isRealMonthDay, `${label} must be a valid date in MM-DD format`);

// El formulario mantiene todos los campos en un único estado, incluso los que no
// corresponden al tipo elegido. Así el esquema de cada variante recibe la misma forma.
const unusedComboFields = {
  taskCategory: z.string(),
  periodicity: CreateComboRuleDTO.shape.periodicity,
  tasksCompleted: z.string(),
};
const unusedDateFields = {
  rangeStart: z.string(),
  rangeEnd: z.string(),
};

/**
 * Los esquemas de cada variante se derivan de los DTOs generados por Orval; solo
 * se agregan las conversiones y reglas que existen en el backend pero no en OpenAPI.
 */
const birthdayRuleFormSchema = CreateBirthdayRuleDTO.extend({
  name: nameSchema,
  value: numberInput(valueSchema, "Value must be a positive number"),
  ...unusedComboFields,
  ...unusedDateFields,
});

const comboRuleFormSchema = CreateComboRuleDTO.extend({
  name: nameSchema,
  value: numberInput(valueSchema, "Value must be a positive number"),
  tasksCompleted: numberInput(
    tasksCompletedSchema,
    "Tasks completed must be a whole number greater than or equal to 1",
  ),
  taskCategory: taskCategorySchema,
  ...unusedDateFields,
});

const weekendRuleFormSchema = CreateWeekendRuleDTO.extend({
  name: nameSchema,
  value: numberInput(valueSchema, "Value must be a positive number"),
  ...unusedComboFields,
  ...unusedDateFields,
});

const dateRuleFormSchema = CreateDateRuleDTO.extend({
  name: nameSchema,
  value: numberInput(valueSchema, "Value must be a positive number"),
  rangeStart: monthDaySchema(CreateDateRuleDTO.shape.rangeStart, "Start date"),
  rangeEnd: monthDaySchema(CreateDateRuleDTO.shape.rangeEnd, "End date"),
  ...unusedComboFields,
}).superRefine((value, ctx) => {
  if (value.rangeStart >= value.rangeEnd) {
    ctx.addIssue({
      code: "custom",
      path: ["rangeEnd"],
      message: "End date must be after the start date",
    });
  }
});

const bonusRuleFormSchema = z.discriminatedUnion("type", [
  birthdayRuleFormSchema,
  weekendRuleFormSchema,
  comboRuleFormSchema,
  dateRuleFormSchema,
]);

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
  const categoriesQuery = useGetCategories(groupId, { fetcher: orvalFetcher });

  const categories = categoriesQuery.data?.data ?? [];
  const categoryPlaceholder = categoriesQuery.isPending
    ? "Loading categories..."
    : categoriesQuery.isError
      ? "Categories unavailable"
      : categories.length === 0
        ? "No categories available"
        : "Select a category";
  const categoryOptions = [
    { value: "", label: categoryPlaceholder },
    ...categories.map((category) => ({ value: category.name, label: category.name })),
  ];
  const isCategorySelectDisabled = categoriesQuery.isPending || categoriesQuery.isError || categories.length === 0;

  const formData = useAppForm({
    defaultValues: {
      name: "",
      type: "birthday" as BonusRuleType,
      action: "SUM" as BonusAction,
      value: "",
      taskCategory: "",
      periodicity: "DAILY" as BonusPeriodicity,
      tasksCompleted: "1",
      rangeStart: "",
      rangeEnd: "",
    },
    // Valida recién al enviar y, a partir de ahí, vuelve a validar en cada cambio.
    validationLogic: revalidateLogic(),
    validators: { onDynamic: bonusRuleFormSchema },
    onSubmit: async ({ value }) => {
      const data = CreateBonusRuleRequest.parse(bonusRuleFormSchema.parse(value));
      await createMutation.mutateAsync({ groupId, data });
    },
  });

  return (
    <formData.AppForm>
      <section className={styles.formCard} aria-label="Create bonus rule">
        <h3 className={styles.formTitle}>New rule</h3>
        <formData.FormContainer extraError={getApiError(createMutation.error)} submitLabel="Create rule">
          <formData.AppField name="name" children={(field) => <field.TextField label="Name:" />} />
          <formData.AppField
            name="type"
            children={(field) => <field.SelectField label="Type:" options={RULE_TYPE_OPTIONS} />}
          />
          <formData.AppField
            name="action"
            children={(field) => <field.SelectField label="Action:" options={ACTION_OPTIONS} />}
          />
          <formData.AppField name="value" children={(field) => <field.NumberField label="Value:" />} />
          <formData.Subscribe selector={(state) => state.values.type}>
            {(type) => (
              <>
                {type === "combo" && (
                  <>
                    <formData.AppField
                      name="taskCategory"
                      children={(field) => (
                        <field.SelectField
                          label="Category:"
                          options={categoryOptions}
                          disabled={isCategorySelectDisabled}
                        />
                      )}
                    />
                    <formData.AppField
                      name="periodicity"
                      children={(field) => <field.SelectField label="Reset period:" options={PERIODICITY_OPTIONS} />}
                    />
                    <formData.AppField
                      name="tasksCompleted"
                      children={(field) => <field.NumberField label="Tasks to complete:" min={1} />}
                    />
                    {categoriesQuery.isError && (
                      <p className={styles.inlineError} role="alert">
                        {getApiErrorMessage(categoriesQuery.error)}
                      </p>
                    )}
                  </>
                )}
                {type === "date" && (
                  <>
                    <formData.AppField
                      name="rangeStart"
                      children={(field) => <field.MonthDayField label="Start date (MM-DD):" />}
                    />
                    <formData.AppField
                      name="rangeEnd"
                      children={(field) => <field.MonthDayField label="End date (MM-DD):" />}
                    />
                  </>
                )}
                <p className={styles.hint}>{RULE_TYPE_DESCRIPTIONS[type]}</p>
              </>
            )}
          </formData.Subscribe>
        </formData.FormContainer>
        <button className={styles.cancelButton} type="button" onClick={onCancel}>
          Cancel
        </button>
      </section>
    </formData.AppForm>
  );
};
