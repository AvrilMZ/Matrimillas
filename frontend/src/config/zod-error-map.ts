import { z } from "zod";

/**
 * Mensajes amigables por defecto para los schemas generados por orval, que no incluyen
 * mensajes propios y expondrían el patrón de la regex en crudo. Los mensajes explícitos
 * (por ejemplo `.min(1, "...")`) tienen prioridad y no se ven afectados.
 */
export const configureZodErrorMap = () => {
  z.config({
    customError: (issue) => {
      switch (issue.code) {
        case "too_small":
          if (issue.origin === "string") return `Must be at least ${issue.minimum} characters`;
          return undefined;
        case "too_big":
          if (issue.origin === "string") return `Must be at most ${issue.maximum} characters`;
          return undefined;
        case "invalid_format":
          if (issue.format === "regex") return "Contains invalid characters";
          if (issue.format === "email") return "Enter a valid email address";
          return undefined;
        case "invalid_type":
          return "This field is required";
        default:
          return undefined;
      }
    },
  });
};
