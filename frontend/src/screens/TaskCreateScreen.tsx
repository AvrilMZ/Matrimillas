import { useEffect, useRef } from "react";
import { useLocation, useParams } from "wouter";
import { z } from "zod";

import { useCreateTask, useGetCategories, useGetFavorites, useGetMembers, useGetUser } from "@/api/model";
import { FavoriteTaskDTO, TaskDTO } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { FavoriteCatalog } from "@/components/TaskCatalog/FavoriteCatalog";
import { Catalog } from "@/components/TaskCatalog/TaskCatalog";
import { getApiError } from "@/config/api-error";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./TaskCreateScreen.module.css";

const TaskFormSchema = z
  .object({
    title: z.string().min(3, "Title must be at least 3 characters"),
    maxMembersPerSubmission: z.string().regex(/^[1-9]\d*$/, "At least one member is required"),
    maxParticipants: z.string().regex(/^[1-9]\d*$/, "At least one participant is required"),
    dueDate: z.iso.date("Due date is required"),
    approvalMethod: z.enum(["NO_APPROVAL_NEEDED", "ONE_REVIEWER_APPROVED", "ALL_REVIEWERS_APPROVED"]),
    priority: z.enum(["LOW", "MEDIUM", "HIGH"]),
    evidenceType: z.enum(["IMAGE", "VIDEO", "DOCUMENT", "NONE"]),
    initialValue: z.string().regex(/^[1-9]\d*$/, "Value must be a positive integer"),
    categoryName: z.string().min(1, "Category is required"),
    participantUsernames: z.array(z.string()),
  })
  .superRefine((value, ctx) => {
    if (value.participantUsernames.length > Number(value.maxParticipants)) {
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
  const memberOptions = (membersQuery.data?.data ?? []).flatMap((member) =>
    member.username ? [{ value: member.username, label: member.username }] : [],
  );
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

  const formData = useAppForm({
    defaultValues: {
      title: "",
      maxMembersPerSubmission: "1",
      maxParticipants: "1",
      dueDate: "",
      approvalMethod: "ONE_REVIEWER_APPROVED" as "NO_APPROVAL_NEEDED" | "ONE_REVIEWER_APPROVED" | "ALL_REVIEWERS_APPROVED",
      priority: "MEDIUM" as "LOW" | "MEDIUM" | "HIGH",
      evidenceType: "NONE" as "IMAGE" | "VIDEO" | "DOCUMENT" | "NONE",
      initialValue: "5",
      categoryName: "",
      participantUsernames: [] as string[],
    },
    validators: {
      onChange: TaskFormSchema,
    },
    onSubmit: async ({ value }) =>
      mutate({
        groupId: Number(id),
        data: {
          title: value.title,
          maxMembersPerSubmission: Number(value.maxMembersPerSubmission),
          maxParticipants: Number(value.maxParticipants),
          dueDate: `${value.dueDate}T00:00:00.000Z`,
          approvalMethod: value.approvalMethod,
          priority: value.priority,
          evidenceType: value.evidenceType === "NONE" ? undefined : value.evidenceType,
          initialValue: Number(value.initialValue),
          categoryName: value.categoryName,
          participantUsernames: value.participantUsernames,
        },
      }),
  });

  const fillForm = (task: TaskDTO) => {
    formData.setFieldValue("title", task.title);
    formData.setFieldValue("maxMembersPerSubmission", String(task.maxMembersPerSubmission ?? 1));
    formData.setFieldValue("maxParticipants", String(task.maxParticipants ?? 1));
    formData.setFieldValue("dueDate", task.dueDate.slice(0, 10));
    formData.setFieldValue(
      "approvalMethod",
      !isAdmin && task.approvalMethod === "NO_APPROVAL_NEEDED" ? "ONE_REVIEWER_APPROVED" : task.approvalMethod,
    );
    formData.setFieldValue("priority", task.priority);
    formData.setFieldValue("evidenceType", task.evidenceType ?? "NONE");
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
    formData.setFieldValue("evidenceType", favorite.evidenceType ?? "NONE");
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
                  children={(field) => <field.NumberField label="Maximum members per submission:" />}
                />
                <formData.AppField
                  name="maxParticipants"
                  children={(field) => <field.NumberField label="Maximum participants:" />}
                />
                <formData.AppField
                  name="participantUsernames"
                  children={(field) => (
                    <field.CheckboxGroupField
                      label="Participants:"
                      description={
                        membersQuery.isPending
                          ? "Loading group members..."
                          : membersQuery.isError
                            ? "Could not load group members."
                            : "Select members to add now. Leave all unchecked to let group members join later."
                      }
                      options={memberOptions}
                      disabled={membersQuery.isPending}
                      onChange={(usernames) => {
                        if (usernames.length > Number(formData.state.values.maxParticipants)) {
                          formData.setFieldValue("maxParticipants", String(usernames.length));
                        }
                      }}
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
                  name="evidenceType"
                  children={(field) => (
                    <field.SelectField
                      label="Evidence required"
                      options={[
                        { value: "NONE", label: "None" },
                        { value: "IMAGE", label: "Image" },
                        { value: "VIDEO", label: "Video" },
                        { value: "DOCUMENT", label: "Document" },
                      ]}
                    />
                  )}
                />
                <formData.AppField
                  name="initialValue"
                  children={(field) => <field.NumberField label="Initial value:" />}
                />
                <formData.AppField
                  name="categoryName"
                  children={(field) => (
                    <field.SelectField
                      label="Category"
                      options={categories.map((cat) => ({ value: cat.name, label: cat.name }))}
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
