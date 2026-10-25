import { type CreateBonusRuleRequest } from "@/api/schemas";

/**
 * Los enums se derivan de los DTOs generados por Orval para no duplicar las
 * literales del backend.
 */
export type BonusAction = CreateBonusRuleRequest["action"];
export type BonusRuleType = CreateBonusRuleRequest["type"];
export type BonusPeriodicity = Extract<CreateBonusRuleRequest, { type: "combo" }>["periodicity"];

export const ACTION_OPTIONS: Array<{ value: BonusAction; label: string }> = [
  { value: "SUM", label: "Add points" },
  { value: "PRODUCT", label: "Multiply points" },
];

export const RULE_TYPE_OPTIONS: Array<{ value: BonusRuleType; label: string }> = [
  { value: "birthday", label: "Birthday" },
  { value: "weekend", label: "Weekend" },
  { value: "combo", label: "Combo" },
  { value: "date", label: "Date range" },
];

export const RULE_TYPE_LABELS: Record<BonusRuleType, string> = {
  birthday: "Birthday",
  weekend: "Weekend",
  combo: "Combo",
  date: "Date range",
};

export const RULE_TYPE_DESCRIPTIONS: Record<BonusRuleType, string> = {
  birthday: "Applies when a task is submitted on the member's birthday.",
  weekend: "Applies when a task is submitted on a Saturday or Sunday.",
  combo: "Applies after a member completes the configured number of tasks in one category.",
  date: "Applies to tasks submitted inside a yearly date range. The end date is excluded.",
};

export const PERIODICITY_OPTIONS: Array<{ value: BonusPeriodicity; label: string }> = [
  { value: "DAILY", label: "Daily" },
  { value: "WEEKLY", label: "Weekly" },
  { value: "MONTHLY", label: "Monthly" },
];

export const PERIODICITY_LABELS: Record<BonusPeriodicity, string> = {
  DAILY: "Daily",
  WEEKLY: "Weekly",
  MONTHLY: "Monthly",
};

/** "x2" para multiplicadores y "+5" para sumas. */
export const formatBonusValue = (action: BonusAction | undefined, value: number | undefined): string => {
  if (value === undefined) return "—";
  return action === "PRODUCT" ? `x${value}` : `+${value}`;
};

/** Texto corto de la acción, usado en el title del valor de cada tarjeta. */
export const formatBonusAction = (action: BonusAction | undefined): string => {
  if (action === "PRODUCT") return "Multiplier";
  if (action === "SUM") return "Bonus";
  return "—";
};
