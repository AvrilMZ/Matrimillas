import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";

import { getGetGroupByIdQueryKey, useChangeDebtLimit, useGetGroupById } from "@/api/model";
import inputStyles from "@/components/PointTransfers/PointTransfers.module.css";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";
import styles from "@/screens/GroupConfigScreen.module.css";

export const DebtLimitSettings = ({ groupId }: { groupId: number }) => {
  const queryClient = useQueryClient();
  const groupQuery = useGetGroupById(groupId, { fetcher: orvalFetcher });
  const [value, setValue] = useState("");
  const [saved, setSaved] = useState(false);

  const changeDebtLimit = useChangeDebtLimit({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => {
        setSaved(true);
        setValue("");
        queryClient.invalidateQueries({ queryKey: getGetGroupByIdQueryKey(groupId) });
      },
    },
  });

  return (
    <section className={styles.card} aria-labelledby="debt-limit-heading">
      <div className={styles.sectionHeader}>
        <div>
          <h2 id="debt-limit-heading">Debt limit</h2>
          <p>
            Maximum points a member can owe. Current limit:{" "}
            <strong>{groupQuery.data?.data.debtLimit ?? "…"} pts</strong>
          </p>
        </div>
        <form
          style={{ display: "flex", alignItems: "center", gap: "0.75rem" }}
          onSubmit={(event) => {
            event.preventDefault();
            setSaved(false);
            changeDebtLimit.mutate({ groupId, data: { debtLimit: Number(value) } });
          }}
        >
          <input
            className={inputStyles.input}
            style={{ maxWidth: "12rem" }}
            type="number"
            min={0}
            required
            aria-label="New debt limit"
            placeholder="e.g. 50"
            value={value}
            onChange={(event) => setValue(event.target.value)}
          />
          <button className={styles.primaryButton} type="submit" disabled={changeDebtLimit.isPending}>
            Save
          </button>
        </form>
      </div>
      {changeDebtLimit.isError && (
        <p className={inputStyles.error} role="alert">
          {getApiErrorMessage(changeDebtLimit.error)}
        </p>
      )}
      {saved && (
        <p className={inputStyles.success} role="status">
          Debt limit updated.
        </p>
      )}
    </section>
  );
};
