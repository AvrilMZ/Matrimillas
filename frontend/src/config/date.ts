export const ARGENTINA_TIME_ZONE = "America/Argentina/Buenos_Aires";

export const todayInArgentina = () => {
  const parts = new Intl.DateTimeFormat("en-CA", {
    timeZone: ARGENTINA_TIME_ZONE,
    year: "numeric",
    month: "2-digit",
    day: "2-digit",
  }).formatToParts(new Date());
  const part = (type: Intl.DateTimeFormatPartTypes) => parts.find((item) => item.type === type)?.value ?? "";
  return `${part("year")}-${part("month")}-${part("day")}`;
};

export const parseLocalDate = (value: string) => {
  const [year, month, day] = value.slice(0, 10).split("-").map(Number);
  return new Date(Date.UTC(year, month - 1, day));
};

export const formatDate = (value: string, options: Intl.DateTimeFormatOptions = {}) =>
  new Intl.DateTimeFormat("en-US", {
    timeZone: "UTC",
    ...options,
  }).format(parseLocalDate(value));

export const formatDateTime = (value: string | Date) =>
  new Intl.DateTimeFormat("en-US", {
    timeZone: ARGENTINA_TIME_ZONE,
    dateStyle: "medium",
    timeStyle: "short",
  }).format(typeof value === "string" ? new Date(value) : value);

export const daysUntil = (value: string) => {
  const due = parseLocalDate(value).getTime();
  const today = parseLocalDate(todayInArgentina()).getTime();
  return Math.round((due - today) / 86_400_000);
};

export const hourInArgentina = () =>
  Number(
    new Intl.DateTimeFormat("en-US", {
      timeZone: ARGENTINA_TIME_ZONE,
      hour: "2-digit",
      hourCycle: "h23",
    }).format(new Date()),
  );

export const addDaysToToday = (days: number) => {
  const date = parseLocalDate(todayInArgentina());
  date.setUTCDate(date.getUTCDate() + days);
  return date.toISOString().slice(0, 10);
};
