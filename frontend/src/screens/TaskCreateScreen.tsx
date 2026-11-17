import { useEffect, useId, useRef } from "react";
import { useLocation, useParams } from "wouter";
import { z } from "zod";

import {
  useCreateTask,
  useGetCategories,
  useGetFavorites,
  useGetLeaderboard,
  useGetMembers,
  useGetUser,
} from "@/api/model";
import { FavoriteTaskDTO, TaskDTO } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { MemberPicker } from "@/components/MemberPicker/MemberPicker";
import { toMemberOptions } from "@/components/MemberPicker/memberOptions";
import { FavoriteCatalog } from "@/components/TaskCatalog/FavoriteCatalog";
import { Catalog } from "@/components/TaskCatalog/TaskCatalog";
import { getApiError } from "@/config/api-error";
import { todayInArgentina } from "@/config/date";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./TaskCreateScreen.module.css";

const TaskFormSchema = z
  .object({
    title: z.string().min(3, "Title must be at least 3 characters"),
    maxMembersPerSubmission: z.string().regex(/^[1-9]\d*$/, "At least one submission is required"),
    maxParticipants: z.string().regex(/^[1-9]\d*$/, "At least one participant is required"),
    dueDate: z.iso.date("Due date is required"),
    approvalMethod: z.enum(["NO_APPROVAL_NEEDED", "ONE_REVIEWER_APPROVED", "ALL_REVIEWERS_APPROVED"]),
    priority: z.enum(["LOW", "MEDIUM", "HIGH"]),
    evidenceTypes: z.array(z.enum(["IMAGE", "VIDEO", "DOCUMENT"])),
    evidenceRequired: z.boolean(),
    initialValue: z.string().regex(/^[1-9]\d*$/, "Value must be a positive integer"),
    categoryName: z.string().min(1, "Category is required"),
    participantUsernames: z.array(z.string()),
  })
  .superRefine((value, ctx) => {
    const maxParticipantsIsValid = /^[1-9]\d*$/.test(value.maxParticipants);
    if (maxParticipantsIsValid && value.participantUsernames.length > Number(value.maxParticipants)) {
      ctx.addIssue({
        code: "custom",
        path: ["maxParticipants"],
        message: "Maximum participants must be at least the number of selected participants",
      });
    }
  });

export const TaskCreateScreen = () => {
  const [, navigate] = useLocation();
  const { id } = useParams();
  const dialogRef = useRef<HTMLDialogElement>(null);
  const participantsFieldId = useId();

  const close = () => navigate(`/groups/${id}`);

  useEffect(() => {
    const dialog = dialogRef.current;
    if (dialog && !dialog.open) dialog.showModal();
  }, []);

  const { mutate, error } = useCreateTask({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => navigate(`/groups/${id}`),
    },
  });

  const categoriesQuery = useGetCategories(Number(id), { fetcher: orvalFetcher });
  const categories = categoriesQuery.data?.data ?? [];
  const membersQuery = useGetMembers(Number(id), { fetcher: orvalFetcher });
  const favoritesQuery = useGetFavorites(Number(id), { fetcher: orvalFetcher });
  const favorites = favoritesQuery.data?.data ?? [];
  // El leaderboard trae el display name de cada miembro; si falla, se muestran solo los usernames.
  const leaderboardQuery = useGetLeaderboard(Number(id), { fetcher: orvalFetcher });
  const memberOptions = toMemberOptions(membersQuery.data?.data ?? [], leaderboardQuery.data?.data);
  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const currentUsername = userQuery.data?.data.username;
  const isAdmin =
    Boolean(currentUsername) &&
    (membersQuery.data?.data ?? []).some(
      (member) => member.username === currentUsername && member.role === "ADMIN",
    );

  const approvalMethodOptions = [
    ...(isAdmin ? [{ value: "NO_APPROVAL_NEEDED", label: "No approval needed" }] : []),
    { value: "ONE_REVIEWER_APPROVED", label: "One reviewer" },
    { value: "ALL_REVIEWERS_APPROVED", label: "All reviewers" },
  ];

  const evidenceOptions = [
    { value: "IMAGE", label: "Image" },
    { value: "VIDEO", label: "Video" },
    { value: "DOCUMENT", label: "Document" },
  ];

  const formData = useAppForm({
    canSubmitWhenInvalid: true,
    defaultValues: {
      title: "",
      maxMembersPerSubmission: "1",
      maxParticipants: "1",
      dueDate: todayInArgentina(),
      approvalMethod: "ONE_REVIEWER_APPROVED" as "NO_APPROVAL_NEEDED" | "ONE_REVIEWER_APPROVED" | "ALL_REVIEWERS_APPROVED",
      priority: "MEDIUM" as "LOW" | "MEDIUM" | "HIGH",
      evidenceTypes: [] as Array<"IMAGE" | "VIDEO" | "DOCUMENT">,
      evidenceRequired: false,
      initialValue: "5",
      categoryName: "",
      participantUsernames: [] as string[],
    },
    validators: {
      onChange: TaskFormSchema,
      onSubmit: TaskFormSchema,
    },
    onSubmit: async ({ value }) =>
      mutate({
        groupId: Number(id),
        data: {
          title: value.title,
          maxMembersPerSubmission: Number(value.maxMembersPerSubmission),
          maxParticipants: Number(value.maxParticipants),
          dueDate: value.dueDate,
          approvalMethod: value.approvalMethod,
          priority: value.priority,
          evidenceTypes: value.evidenceTypes,
          evidenceRequired: value.evidenceTypes.length > 0 && value.evidenceRequired,
          initialValue: Number(value.initialValue),
          categoryName: value.categoryName,
          participantUsernames: value.participantUsernames,
        },
      }),
  });

  // Al cargar las categorías, si el campo no fue seteado aún, inicializar con la primera categoría disponible
  useEffect(() => {
    if (categories.length > 0 && !formData.state.values.categoryName) {
      formData.setFieldValue("categoryName", categories[0].name);
    }
  }, [categories, formData]);

  const fillForm = (task: TaskDTO) => {
    formData.setFieldValue("title", task.title);
    formData.setFieldValue("maxMembersPerSubmission", String(task.maxMembersPerSubmission ?? 1));
    formData.setFieldValue("maxParticipants", String(task.maxParticipants ?? 1));
    formData.setFieldValue("dueDate", task.dueDate);
    formData.setFieldValue(
      "approvalMethod",
      !isAdmin && task.approvalMethod === "NO_APPROVAL_NEEDED" ? "ONE_REVIEWER_APPROVED" : task.approvalMethod,
    );
    formData.setFieldValue("priority", task.priority);
    formData.setFieldValue("evidenceTypes", (task.evidenceTypes ?? []) as Array<"IMAGE" | "VIDEO" | "DOCUMENT">);
    formData.setFieldValue("evidenceRequired", Boolean(task.evidenceRequired));
    formData.setFieldValue("initialValue", String(task.averageValuation));
    formData.setFieldValue("categoryName", task.categoryName);
    formData.setFieldValue("participantUsernames", []);
  };

  const fillFromFavorite = (favorite: FavoriteTaskDTO) => {
    formData.setFieldValue("title", favorite.title ?? "");
    formData.setFieldValue("maxMembersPerSubmission", String(favorite.maxMembersPerSubmission ?? 1));
    formData.setFieldValue("maxParticipants", String(favorite.maxParticipants ?? 1));
    formData.setFieldValue("approvalMethod", favorite.approvalMethod ?? "NO_APPROVAL_NEEDED");
    formData.setFieldValue("priority", favorite.priority ?? "MEDIUM");
    const favoriteTypes = (favorite.evidenceTypes ?? []) as Array<"IMAGE" | "VIDEO" | "DOCUMENT">;
    formData.setFieldValue("evidenceTypes", favoriteTypes);
    formData.setFieldValue("evidenceRequired", Boolean(favorite.evidenceRequired));
    formData.setFieldValue("initialValue", String(Math.max(1, Math.round(favorite.averageValuation ?? 5))));
    if (categories.some((category) => category.name === favorite.categoryName)) {
      formData.setFieldValue("categoryName", favorite.categoryName ?? "");
    }
    formData.setFieldValue("participantUsernames", []);
  };

  return (
    <CommonLayout>
      <dialog
        ref={dialogRef}
        className={styles.dialog}
        aria-labelledby="create-task-title"
        onClose={close}
        onClick={(e) => {
          // click en el backdrop (el target es el <dialog> mismo)
          if (e.target === e.currentTarget) e.currentTarget.close();
        }}
      >
        <header className={styles.dialogHeader}>
          <div>
            <p className={styles.eyebrow}>Group task</p>
            <h1 className={styles.title} id="create-task-title">
              Create new task
            </h1>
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

        <div className={styles.body}>
          <section className={styles.section}>
            <div className={styles.sectionHeading}>
              <div>
                <h2 className={styles.sectionTitle}>Your favorites</h2>
                <p className={styles.sectionDescription}>
                  Reuse a task you marked as favorite. You can edit every field before creating it.
                </p>
              </div>
              {favorites.length > 0 && (
                <span className={styles.templateCount}>
                  {favorites.length} {favorites.length === 1 ? "favorite" : "favorites"}
                </span>
              )}
            </div>
            <FavoriteCatalog favorites={favorites} isPending={favoritesQuery.isPending} onSelect={fillFromFavorite} />
          </section>

          <section className={styles.section}>
            <div className={styles.sectionHeading}>
              <div>
                <h2 className={styles.sectionTitle}>Start from a template</h2>
                <p className={styles.sectionDescription}>
                  Select a predefined task to fill the form. It will only be created when you submit.
                </p>
              </div>
              <span className={styles.templateCount}>8 templates</span>
            </div>
            <Catalog onSelect={fillForm} />
          </section>

          <section className={styles.section}>
            <h2 className={styles.sectionTitle}>Task details</h2>
            <p className={styles.sectionDescription}>
              Define the rules for this task and how submissions will be reviewed.
            </p>
            <formData.AppForm>
              <formData.FormContainer extraError={getApiError(error)}>
                <formData.AppField name="title" children={(field) => <field.TextField label="Title:" />} />
                <formData.AppField
                  name="maxMembersPerSubmission"
                  children={(field) => <field.NumberField label="Maximum submissions:" min={1} />}
                />
                <formData.AppField
                  name="maxParticipants"
                  children={(field) => <field.NumberField label="Maximum participants:" min={1} />}
                />
                <formData.Subscribe
                  selector={(state) => Number(state.values.maxParticipants) || 0}
                  children={(maxParticipants) => (
                    <formData.AppField
                      name="participantUsernames"
                      children={(field) => (
                        <>
                          <label htmlFor={participantsFieldId}>Participants:</label>
                          <div className={styles.participantsField}>
                            <p className={styles.fieldDescription}>
                              {membersQuery.isPending
                                ? "Loading group members..."
                                : membersQuery.isError
                                  ? "Could not load group members."
                                  : "Select members to add now. Leave it empty to let group members join later."}
                            </p>
                            <MemberPicker
                              id={participantsFieldId}
                              members={memberOptions}
                              selected={field.state.value ?? []}
                              maxSelected={maxParticipants}
                              allowExceedingMax
                              disabled={membersQuery.isPending}
                              placeholder="No participants selected"
                              emptyMessage="This group has no members."
                              onChange={(usernames) => {
                                if (usernames.length > Number(formData.state.values.maxParticipants)) {
                                  formData.setFieldValue("maxParticipants", String(usernames.length));
                                }
                                field.handleChange(usernames);
                                field.handleBlur();
                              }}
                            />
                          </div>
                        </>
                      )}
                    />
                  )}
                />
                <formData.AppField name="dueDate" children={(field) => <field.DateField label="Due date:" />} />
                <formData.AppField
                  name="approvalMethod"
                  children={(field) => (
                    <field.SelectField
                      label="Approval method"
                      options={approvalMethodOptions}
                    />
                  )}
                />
                <formData.AppField
                  name="priority"
                  children={(field) => (
                    <field.SelectField
                      label="Priority"
                      options={[
                        { value: "LOW", label: "Low" },
                        { value: "MEDIUM", label: "Medium" },
                        { value: "HIGH", label: "High" },
                      ]}
                    />
                  )}
                />
                <formData.AppField
                  name="evidenceTypes"
                  children={(field) => (
                    <field.CheckboxGroupField
                      label="Accepted evidence types:"
                      description="Select any combination (or none for honor system)."
                      options={evidenceOptions}
                      onChange={(types) => {
                        if (types.length === 0) {
                          formData.setFieldValue("evidenceRequired", false);
                        }
                      }}
                    />
                  )}
                />
                <formData.Subscribe
                  selector={(state) => (state.values.evidenceTypes ?? []).length > 0}
                  children={(hasEvidenceTypes) =>
                    hasEvidenceTypes ? (
                      <formData.AppField
                        name="evidenceRequired"
                        children={(field) => (
                          <field.CheckboxField
                            label="Evidence is mandatory"
                            description="If checked, members must provide at least one accepted evidence."
                          />
                        )}
                      />
                    ) : null
                  }
                />
                <formData.AppField
                  name="initialValue"
                  children={(field) => <field.NumberField label="Initial value:" min={1} />}
                />
                <formData.AppField
                  name="categoryName"
                  children={(field) => (
                    <field.SelectField
                      label="Category"
                      options={[
                        { value: "", label: "Select a category" },
                        ...categories.map((cat) => ({ value: cat.name, label: cat.name })),
                      ]}
                    />
                  )}
                />
              </formData.FormContainer>
            </formData.AppForm>
          </section>
        </div>
      </dialog>
    </CommonLayout>
  );
};
