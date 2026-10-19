import { useFormContext } from "@/config/form-context";

import styles from "./SubmitButton.module.css";

export const SubmitButton = ({ label = "Submit" }: { label?: string }) => {
    const form = useFormContext();

    return (
        <form.Subscribe
            selector={(state) => [state.canSubmit, state.isSubmitting]}
            children={([canSubmit, isSubmitting]) => (
                <button type="submit" className={styles.button} disabled={!canSubmit}>
                    {isSubmitting ? "..." : label}
                </button>
            )}
        />
    );
};