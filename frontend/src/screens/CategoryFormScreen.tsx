import { useEffect, useRef } from "react";
import { useLocation, useParams } from "wouter";
import { z } from "zod";

import { useCreateCategory, useGetCategory, useUpdateCategory } from "@/api/model";
import { CreateGroupCategoryDTO, ModifyGroupCategory } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./CategoryFormScreen.module.css";

enum DurationUnit {
  Minutes = "minutes",
  Hours = "hours",
  Days = "days",
  Months = "months",
}

const durationUnitToIsoToken: Record<DurationUnit, string> = {
  [DurationUnit.Minutes]: "PTM",
  [DurationUnit.Hours]: "PTH",
  [DurationUnit.Days]: "PD",
  [DurationUnit.Months]: "PM",
};

const isoTokenToDurationUnit = Object.fromEntries(
  Object.entries(durationUnitToIsoToken).map(([unit, token]) => [token, unit]),
) as Record<string, DurationUnit>;

const durationUnitOptions = [
  { value: DurationUnit.Minutes, label: "Minutes" },
  { value: DurationUnit.Hours, label: "Hours" },
  { value: DurationUnit.Days, label: "Days" },
  { value: DurationUnit.Months, label: "Months" },
];

const categoryFormSchema = CreateGroupCategoryDTO.omit({ cooldown: true }).extend({
  maxSubmissions: z
    .string()
    .transform((value) => (value.trim() === "" ? undefined : Number(value)))
    .pipe(CreateGroupCategoryDTO.shape.maxSubmissions),
  cooldownAmount: z
    .string()
    .refine(
      (value) => value.trim() === "" || (Number.isFinite(Number(value)) && Number(value) > 0),
      "Cooldown must be a positive number",
    ),
  cooldownUnit: z.enum(DurationUnit),
});

const toIsoDuration = (amount: string, unit: DurationUnit) => {
  if (amount.trim() === "") return undefined;
  const numericAmount = Number(amount);
  if (!Number.isFinite(numericAmount) || numericAmount <= 0) {
    throw new Error("Duration must be a positive number");
  }

  const isoToken = durationUnitToIsoToken[unit];
  const isoPrefix = isoToken.startsWith("PT") ? "PT" : "P";
  const designator = isoToken.slice(isoPrefix.length);
  return `${isoPrefix}${numericAmount}${designator}`;
};

const fromIsoDuration = (duration: string): { amount: string; unit: DurationUnit } => {
  const match = duration.match(/^(PT|P)(\d+(?:\.\d+)?)(M|H|D)$/);
  if (!match) throw new Error(`Unsupported cooldown duration: ${duration}`);

  const isoToken = `${match[1]}${match[3]}`;
  const unit = isoTokenToDurationUnit[isoToken];
  if (!unit) throw new Error(`Unsupported cooldown duration: ${duration}`);
  return { amount: match[2], unit };
};

export const CategoryFormScreen = () => {
  const [, navigate] = useLocation();
  const { id, categoryName } = useParams();
  const dialogRef = useRef<HTMLDialogElement>(null);
  const groupId = Number(id);
  const isEditing = categoryName !== undefined;
  const decodedCategoryName = categoryName ? decodeURIComponent(categoryName) : undefined;
  const close = () => navigate(`/groups/${id}/config`);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (dialog && !dialog.open) dialog.showModal();
  }, []);

  const categoryQuery = useGetCategory(groupId, decodedCategoryName ?? "", {
    fetcher: orvalFetcher,
    query: { enabled: isEditing },
  });
  const createCategory = useCreateCategory({
    fetcher: orvalFetcher,
    mutation: { onSuccess: () => navigate(`/groups/${id}/config`) },
  });
  const updateCategory = useUpdateCategory({
    fetcher: orvalFetcher,
    mutation: { onSuccess: () => navigate(`/groups/${id}/config`) },
  });

  const formData = useAppForm({
    defaultValues: { name: "", maxSubmissions: "", cooldownAmount: "", cooldownUnit: DurationUnit.Days },
    validators: { onChange: categoryFormSchema },
    onSubmit: async ({ value }) => {
      const data = {
        name: value.name,
        ...(value.maxSubmissions ? { maxSubmissions: Number(value.maxSubmissions) } : {}),
        ...(value.cooldownAmount ? { cooldown: toIsoDuration(value.cooldownAmount, value.cooldownUnit) } : {}),
      };

      if (isEditing) {
        await updateCategory.mutateAsync({
          groupId,
          categoryName: decodedCategoryName ?? "",
          data: ModifyGroupCategory.parse(data),
        });
      } else {
        await createCategory.mutateAsync({ groupId, data: CreateGroupCategoryDTO.parse(data) });
      }
    },
  });

  useEffect(() => {
    const category = categoryQuery.data?.data;
    if (!category) return;
    formData.setFieldValue("name", category.name);
    formData.setFieldValue("maxSubmissions", category.maxSubmissions?.toString() ?? "");
    if (category.cooldown) {
      const duration = fromIsoDuration(category.cooldown);
      formData.setFieldValue("cooldownAmount", duration.amount);
      formData.setFieldValue("cooldownUnit", duration.unit);
    }
  }, [categoryQuery.data, formData]);

  const mutationError = createCategory.error ?? updateCategory.error;
  const renderForm = () => (
    <div className={styles.body}>
      <section className={styles.section}>
        <div className={styles.formIntro}>
          <span className={styles.icon} aria-hidden="true">
            +
          </span>
          <div>
            <h2>{isEditing ? "Update category details" : "Set up a new category"}</h2>
            <p>Categories help organize tasks and define how often submissions can be made.</p>
          </div>
        </div>
        <formData.AppForm>
          <formData.FormContainer extraError={mutationError && new Error(mutationError.info?.detail)}>
            <formData.AppField name="name" children={(field) => <field.TextField label="Name:" />} />
            <formData.AppField
              name="maxSubmissions"
              children={(field) => <field.NumberField label="Maximum submissions:" />}
            />
            <formData.AppField
              name="cooldownAmount"
              children={(field) => <field.NumberField label="Cooldown amount:" />}
            />
            <formData.AppField
              name="cooldownUnit"
              children={(field) => <field.SelectField label="Cooldown unit:" options={durationUnitOptions} />}
            />
          </formData.FormContainer>
        </formData.AppForm>
        <button className={styles.cancelButton} type="button" onClick={() => dialogRef.current?.close()}>
          Cancel
        </button>
      </section>
    </div>
  );

  return (
    <CommonLayout>
      <dialog
        ref={dialogRef}
        className={styles.dialog}
        aria-labelledby="category-dialog-title"
        onClose={close}
        onClick={(event) => {
          if (event.target === event.currentTarget) event.currentTarget.close();
        }}
      >
        <header className={styles.dialogHeader}>
          <div>
            <p className={styles.eyebrow}>Group settings</p>
            <h1 className={styles.title} id="category-dialog-title">
              {isEditing ? "Edit category" : "Add category"}
            </h1>
            <p className={styles.description}>
              {isEditing
                ? "Change the rules for this category."
                : "Create a category to keep your group's tasks organized."}
            </p>
          </div>
          <button
            className={styles.closeButton}
            type="button"
            aria-label="Close"
            onClick={() => dialogRef.current?.close()}
          >
            ×
          </button>
        </header>
        {isEditing ? <QueryBoundary query={categoryQuery}>{renderForm}</QueryBoundary> : renderForm()}
      </dialog>
    </CommonLayout>
  );
};
