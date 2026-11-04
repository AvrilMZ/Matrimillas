import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRef, useState } from "react";

import {
  getDeletionPreview,
  getGetCategoriesQueryKey,
  getGetTasksForGroupQueryKey,
  useDeleteCategory,
} from "@/api/model";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./DeleteCategoryButton.module.css";

type DeleteCategoryButtonProps = {
  groupId: number;
  categoryName: string;
};

export const DeleteCategoryButton = ({ groupId, categoryName }: DeleteCategoryButtonProps) => {
  const dialogRef = useRef<HTMLDialogElement | null>(null);
  const [openTasks, setOpenTasks] = useState(0);
  const [isConfirming, setConfirming] = useState(false);
  const queryClient = useQueryClient();

  const deleteMutation = useDeleteCategory({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => {
        dialogRef.current?.close();
        void queryClient.invalidateQueries({ queryKey: getGetCategoriesQueryKey(groupId) });
        void queryClient.invalidateQueries({ queryKey: getGetTasksForGroupQueryKey(groupId, {}) });
      },
    },
  });

  const previewMutation = useMutation({
    mutationFn: () => getDeletionPreview(groupId, categoryName, undefined, orvalFetcher),
    onSuccess: (response) => {
      if (response.data.openTasks > 0) {
        setOpenTasks(response.data.openTasks);
        setConfirming(true);
        dialogRef.current?.showModal();
      } else {
        deleteMutation.mutate({ groupId, categoryName });
      }
    },
  });

  const startDeletion = () => {
    deleteMutation.reset();
    previewMutation.mutate();
  };

  const confirmDeletion = () => deleteMutation.mutate({ groupId, categoryName });

  const error = previewMutation.error ?? deleteMutation.error;
  const isPending = previewMutation.isPending || deleteMutation.isPending;

  return (
    <div className={styles.wrapper}>
      <button className={styles.deleteButton} type="button" onClick={startDeletion} disabled={isPending}>
        Delete
      </button>
      {error && !isConfirming && (
        <p className={styles.error} role="alert">
          {getApiErrorMessage(error)}
        </p>
      )}

      <dialog
        ref={dialogRef}
        className={styles.dialog}
        aria-labelledby={`delete-category-${categoryName}`}
        onClose={() => setConfirming(false)}
        onClick={(event) => {
          if (event.target === event.currentTarget) event.currentTarget.close();
        }}
      >
        <h2 className={styles.dialogTitle} id={`delete-category-${categoryName}`}>
          Delete "{categoryName}"?
        </h2>
        <p className={styles.dialogText}>
          This category has {openTasks} active or pending review {openTasks === 1 ? "task" : "tasks"}. If you delete
          it, all its tasks will be moved to "Sin categoria".
        </p>
        {deleteMutation.isError && (
          <p className={styles.error} role="alert">
            {getApiErrorMessage(deleteMutation.error)}
          </p>
        )}
        <div className={styles.dialogActions}>
          <button className={styles.cancelButton} type="button" onClick={() => dialogRef.current?.close()}>
            Cancel
          </button>
          <button
            className={styles.confirmButton}
            type="button"
            onClick={confirmDeletion}
            disabled={deleteMutation.isPending}
          >
            Delete category
          </button>
        </div>
      </dialog>
    </div>
  );
};
