import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";

import { getGetBonusRulesQueryKey, useDeleteBonusRule, useGetBonusRules, useGetMembers, useGetUser } from "@/api/model";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import { BonusRuleForm } from "./BonusRuleForm";
import styles from "./BonusRules.module.css";
import {
  PERIODICITY_LABELS,
  RULE_TYPE_DESCRIPTIONS,
  RULE_TYPE_LABELS,
  formatBonusAction,
  formatBonusValue,
} from "./bonus-rule-options";

type BonusRulesProps = {
  groupId: number;
};

export const BonusRules = ({ groupId }: BonusRulesProps) => {
  const rulesQuery = useGetBonusRules(groupId, { fetcher: orvalFetcher });
  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const membersQuery = useGetMembers(groupId, { fetcher: orvalFetcher });
  const queryClient = useQueryClient();

  const [isFormOpen, setIsFormOpen] = useState(false);
  const [rulePendingDeletion, setRulePendingDeletion] = useState<number | null>(null);

  const deleteMutation = useDeleteBonusRule({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => {
        queryClient.invalidateQueries({ queryKey: getGetBonusRulesQueryKey(groupId) });
        setRulePendingDeletion(null);
      },
    },
  });

  const currentUsername = userQuery.data?.data.username;
  const isAdmin =
    membersQuery.data?.data.some((member) => member.username === currentUsername && member.role === "ADMIN") ?? false;

  const invalidateRules = () => queryClient.invalidateQueries({ queryKey: getGetBonusRulesQueryKey(groupId) });

  return (
    <section className={styles.container} aria-label="Bonus rules">
      {isAdmin && !isFormOpen && (
        <button className={styles.primaryButton} type="button" onClick={() => setIsFormOpen(true)}>
          Add rule
        </button>
      )}

      {isFormOpen && (
        <BonusRuleForm
          groupId={groupId}
          onCancel={() => setIsFormOpen(false)}
          onCreated={() => {
            setIsFormOpen(false);
            invalidateRules();
          }}
        />
      )}

      <QueryBoundary query={rulesQuery}>
        {(response) => {
          const rules = response.data;

          if (rules.length === 0) {
            return <p className={styles.emptyState}>This group has no bonus rules configured yet.</p>;
          }

          return (
            <ul className={styles.list}>
              {rules.map((rule, index) => {
                const ruleId = rule.id;

                return (
                  <li className={styles.ruleCard} key={ruleId ?? `${rule.type}-${rule.name}-${index}`}>
                    <div className={styles.ruleHeader}>
                      <div>
                        <h3 className={styles.ruleName}>{rule.name ?? "Unnamed rule"}</h3>
                        <p className={styles.ruleDescription}>{RULE_TYPE_DESCRIPTIONS[rule.type]}</p>
                      </div>
                      <span className={styles.badge}>{RULE_TYPE_LABELS[rule.type]}</span>
                    </div>

                    <div className={styles.ruleFooter}>
                      <span className={styles.value} title={formatBonusAction(rule.action)}>
                        {formatBonusValue(rule.action, rule.value)}
                      </span>
                      {rule.type === "combo" && (
                        <>
                          <span className={styles.meta}>
                            {rule.tasksCompleted ?? "?"} {rule.tasksCompleted === 1 ? "task" : "tasks"} in{" "}
                            <strong>{rule.taskCategory}</strong>
                          </span>
                          <span className={styles.meta}>
                            Resets {PERIODICITY_LABELS[rule.resetPeriodicity ?? "DAILY"].toLowerCase()}
                          </span>
                        </>
                      )}
                      {rule.type === "date" && (
                        <span className={styles.meta}>
                          {rule.rangeStart ?? "?"} → {rule.rangeEnd ?? "?"} (end exclusive)
                        </span>
                      )}
                      {isAdmin && ruleId !== undefined && (
                        <button
                          className={styles.deleteButton}
                          type="button"
                          aria-label={`Delete ${rule.name ?? "bonus rule"}`}
                          disabled={deleteMutation.isPending}
                          onClick={() => {
                            if (rulePendingDeletion === ruleId) {
                              deleteMutation.mutate({ groupId, ruleId });
                              return;
                            }
                            setRulePendingDeletion(ruleId);
                          }}
                        >
                          {rulePendingDeletion === ruleId ? "Confirm" : "Delete"}
                        </button>
                      )}
                    </div>
                  </li>
                );
              })}
            </ul>
          );
        }}
      </QueryBoundary>

      {deleteMutation.isError && (
        <p className={styles.error} role="alert">
          {getApiErrorMessage(deleteMutation.error)}
        </p>
      )}
    </section>
  );
};
