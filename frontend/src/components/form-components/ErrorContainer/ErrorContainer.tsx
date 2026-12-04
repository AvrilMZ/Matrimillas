import styles from "./ErrorContainer.module.css";

type Props = {
  errors: Array<{
    message?: string;
  } | string | undefined | null>;
};

export const ErrorContainer = ({ errors }: Props) => {
  const filtered = errors
    .map((err) => (typeof err === "string" ? err : err?.message))
    .filter((msg): msg is string => Boolean(msg && msg.trim().length > 0));

  if (filtered.length === 0) {
    return null;
  }

  return (
    <ul className={styles.errorContainer}>
      {filtered.map((message, index) => (
        <li key={index}>{message}</li>
      ))}
    </ul>
  );
};
