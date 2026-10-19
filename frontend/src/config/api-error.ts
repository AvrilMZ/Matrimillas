export const DEFAULT_ERROR_MESSAGE = "Something went wrong. Please try again.";

/**
 * Extrae un mensaje legible de un error de la API (ProblemDetail de Spring):
 * prioriza `detail`, cae a `title`, luego al mensaje del Error y por último a un genérico.
 */
export const getApiErrorMessage = (error: unknown): string => {
  if (!error) return DEFAULT_ERROR_MESSAGE;
  if (typeof error === "string") return error;

  const info = (error as { info?: unknown }).info;
  if (typeof info === "string") return info;

  if (info && typeof info === "object") {
    const { detail, title } = info as { detail?: unknown; title?: unknown };
    if (typeof detail === "string" && detail.trim()) return detail;
    if (typeof title === "string" && title.trim()) return title;
  }

  if (error instanceof Error && error.message) return error.message;
  return DEFAULT_ERROR_MESSAGE;
};

export const getApiError = (error: unknown): Error | null => (error ? new Error(getApiErrorMessage(error)) : null);
