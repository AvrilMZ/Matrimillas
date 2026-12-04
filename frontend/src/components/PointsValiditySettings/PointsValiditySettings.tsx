import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";

import { getGetGroupByIdQueryKey, useChangePointsValidity, useGetGroupById } from "@/api/model";
import inputStyles from "@/components/PointTransfers/PointTransfers.module.css";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";
import styles from "@/screens/GroupConfigScreen.module.css";

export const PointsValiditySettings = ({ groupId }: { groupId: number }) => {
  const queryClient = useQueryClient();
  const groupQuery = useGetGroupById(groupId, { fetcher: orvalFetcher });
  const [value, setValue] = useState("");
  const [saved, setSaved] = useState(false);

  const changePointsValidity = useChangePointsValidity({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => {
        setSaved(true);
        setValue("");
        queryClient.invalidateQueries({ queryKey: getGetGroupByIdQueryKey(groupId) });
      },
    },
  });

  const group = groupQuery.data?.data;
  // El backend devuelve null cuando el grupo usa la vigencia por defecto, aunque el tipo generado diga opcional.
  const validityDays = group?.pointsValidityDays;
  const hasCustomValidity = validityDays != null;

  return (
    <section className={styles.card} aria-labelledby="points-validity-heading">
      <div className={styles.sectionHeader}>
        <div>
          <h2 id="points-validity-heading">Points validity</h2>
          <p>
            {group === undefined ? (
              "…"
            ) : hasCustomValidity ? (
              <>
                Points expire after <strong>{validityDays} days</strong>
              </>
            ) : (
              "Using the default validity"
            )}
          </p>
        </div>
        <form
          style={{ display: "flex", alignItems: "center", gap: "0.75rem" }}
          onSubmit={(event) => {
            event.preventDefault();
            setSaved(false);
            changePointsValidity.mutate({ groupId, data: { pointsValidityDays: Number(value) } });
          }}
        >
          <input
            className={inputStyles.input}
            style={{ maxWidth: "12rem" }}
            type="number"
            min={1}
            required
            aria-label="New points validity in days"
            placeholder="e.g. 30"
            value={value}
            onChange={(event) => setValue(event.target.value)}
          />
          <button className={styles.primaryButton} type="submit" disabled={changePointsValidity.isPending}>
            Save
          </button>
          {hasCustomValidity && (
            <button
              className={styles.secondaryButton}
              type="button"
              disabled={changePointsValidity.isPending}
              onClick={() => {
                setSaved(false);
                changePointsValidity.mutate({ groupId, data: {} });
              }}
            >
              Use default
            </button>
          )}
        </form>
      </div>
      {changePointsValidity.isError && (
        <p className={inputStyles.error} role="alert">
          {getApiErrorMessage(changePointsValidity.error)}
        </p>
      )}
      {saved && (
        <p className={inputStyles.success} role="status">
          Points validity updated.
        </p>
      )}
    </section>
  );
};
