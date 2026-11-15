import styles from "./ErrorContainer.module.css";

type Props = {
  errors: Array<{
    message: string;
  }>;
};

export const ErrorContainer = ({ errors }: Props) => {
  if (errors.length === 0) {
    return (
      <p className={styles.placeholder} aria-hidden="true">
        err
      </p>
    );
  }

  return (
    <>
      {errors.map((error, index) => (
        <p key={index} className={styles.errorContainer} role="alert">
          {error.message}
        </p>
      ))}
    </>
  );
};
