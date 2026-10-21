import { type BonusRuleCreateDTO } from "@/api/schemas";

/**
 * Los enums se derivan de los DTOs generados por Orval para no duplicar las
 * literales del backend (BonusAction y BonusConditionType).
 */
export type BonusAction = BonusRuleCreateDTO["action"];
export type BonusConditionType = BonusRuleCreateDTO["conditionType"];

export const ACTION_OPTIONS: Array<{ value: BonusAction; label: string }> = [
  { value: "SUM", label: "Add points" },
  { value: "PRODUCT", label: "Multiply points" },
];

export const CONDITION_OPTIONS: Array<{ value: BonusConditionType; label: string }> = [
  { value: "WEEKEND", label: "Weekend" },
  { value: "BIRTHDAY", label: "Birthday" },
  { value: "DATE_RANGE", label: "Date range" },
];

export const CONDITION_LABELS: Record<BonusConditionType, string> = {
  WEEKEND: "Weekend",
  BIRTHDAY: "Birthday",
  DATE_RANGE: "Date range",
};

export const CONDITION_DESCRIPTIONS: Record<BonusConditionType, string> = {
  WEEKEND: "Applies when a task is submitted on a Saturday or a Sunday.",
  BIRTHDAY: "Applies when a task is submitted on the member's birthday.",
  DATE_RANGE: "Applies only between the start date and the end date.",
};

/** "x2" para multiplicadores y "+5" para sumas. */
export const formatBonusValue = (action: BonusAction | undefined, value: number | undefined): string => {
  if (value === undefined) return "—";
  return action === "PRODUCT" ? `x${value}` : `+${value}`;
};

/** Texto corto de la regla, usado en el badge de cada tarjeta. */
export const formatBonusAction = (action: BonusAction | undefined): string => {
  if (action === "PRODUCT") return "Multiplier";
  if (action === "SUM") return "Bonus";
  return "—";
};
