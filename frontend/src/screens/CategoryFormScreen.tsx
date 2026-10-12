import { useEffect } from "react";
import { useLocation, useParams } from "wouter";
import { z } from "zod";

import { useCreateCategory, useGetCategory, useUpdateCategory } from "@/api/model";
import { CreateGroupCategoryDTO, ModifyGroupCategory } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { useAppForm } from "@/config/use-app-form";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { orvalFetcher } from "@/orval-fetcher";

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
  cooldownAmount: z.string().refine(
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
  const groupId = Number(id);
  const isEditing = categoryName !== undefined;
  const decodedCategoryName = categoryName ? decodeURIComponent(categoryName) : undefined;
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
    <>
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
            children={(field) => (
              <field.SelectField
                label="Cooldown unit:"
                options={durationUnitOptions}
              />
            )}
          />
        </formData.FormContainer>
      </formData.AppForm>
      <button type="button" onClick={() => navigate(`/groups/${id}/config`)}>
        Cancel
      </button>
    </>
  );

  return (
    <CommonLayout>
      <h1>{isEditing ? "Edit category" : "Add category"}</h1>
      {isEditing ? (
        <QueryBoundary query={categoryQuery}>{renderForm}</QueryBoundary>
      ) : (
        renderForm()
      )}
    </CommonLayout>
  );
};
