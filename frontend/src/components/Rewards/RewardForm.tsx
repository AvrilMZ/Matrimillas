import { revalidateLogic } from "@tanstack/react-form";
import { z } from "zod";

import { useCreateReward } from "@/api/model";
import { RewardCreateDTO } from "@/api/schemas";
import { ErrorContainer } from "@/components/form-components/ErrorContainer/ErrorContainer";
import { getApiError } from "@/config/api-error";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./Rewards.module.css";

const rewardFormSchema = z.object({
  name: z.string().trim().min(1, "Reward name cannot be blank"),
  cost: z
    .string()
    .refine(
      (value) => value.trim() !== "" && Number.isInteger(Number(value)) && Number(value) > 0,
      "Cost must be a positive whole number",
    ),
});

const toErrorMessages = (error: unknown): string[] =>
  typeof error === "object" && error !== null && "message" in error && typeof error.message === "string"
    ? [error.message]
    : [];

type RewardFormProps = {
  groupId: number;
  onCancel: () => void;
  onCreated: () => void;
};

export const RewardForm = ({ groupId, onCancel, onCreated }: RewardFormProps) => {
  const createMutation = useCreateReward({
    fetcher: orvalFetcher,
    mutation: { onSuccess: onCreated },
  });

  const formData = useAppForm({
    defaultValues: {
      name: "",
      cost: "",
    },
    validationLogic: revalidateLogic(),
    validators: { onDynamic: rewardFormSchema },
    onSubmit: async ({ value }) => {
      const payload = {
        name: value.name.trim(),
        cost: Number(value.cost),
      };

      await createMutation.mutateAsync({ groupId, data: RewardCreateDTO.parse(payload) });
    },
  });

  return (
    <formData.AppForm>
      <section className={styles.formCard} aria-label="Create reward">
        <h3 className={styles.formTitle}>New reward</h3>
        <formData.FormContainer extraError={getApiError(createMutation.error)} submitLabel="Create reward">
          <formData.AppField name="name" children={(field) => <field.TextField label="Name:" />} />
          <formData.AppField name="cost" children={(field) => <field.NumberField label="Cost:" />} />
          <formData.Subscribe
            selector={(state) =>
              Object.values(state.fieldMeta)
                .filter((meta) => !meta.isTouched && state.submissionAttempts === 0)
                .flatMap((meta) => meta.errors.flatMap(toErrorMessages))
            }
          >
            {(messages) => <ErrorContainer errors={messages.map((message) => ({ message }))} />}
          </formData.Subscribe>
        </formData.FormContainer>
        <button className={styles.cancelButton} type="button" onClick={onCancel}>
          Cancel
        </button>
      </section>
    </formData.AppForm>
  );
};
