import { useLocation } from "wouter";

import { useCreateGroup } from "@/api/model";
import { GroupCreateDTO } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupCreateScreen.module.css";

const GroupFormSchema = GroupCreateDTO;

export const GroupCreateScreen = () => {
    const [, navigate] = useLocation();
    const { mutate, error } = useCreateGroup({
        fetcher: orvalFetcher,
        mutation: {
        onSuccess: ({ data }) => navigate(data.id ? `/groups/${data.id}` : "/"),
            },
    });
    const formData = useAppForm({
        defaultValues: { name: "" },
    validators: { onChange: GroupFormSchema },
    onSubmit: async ({ value }) => mutate({ data: { name: value.name } }),
    });

    return (
        <CommonLayout>
            <main className={styles.container}>
                <header className={styles.header}>
                    <p className={styles.eyebrow}>Groups</p>
                    <h1 className={styles.title}>Create a new group</h1>
                    <p className={styles.description}>Choose a name to get your group started.</p>
                </header>

                <section className={styles.formCard}>
                    <formData.AppForm>
                        <formData.FormContainer
                            extraError={error && new Error(typeof error.info === "string" ? error.info : error.info?.title)}
                        >
                            <formData.AppField name="name" children={(field) => <field.TextField label="Group name:" />} />
                        </formData.FormContainer>
                    </formData.AppForm>

                    <button type="button" className={styles.cancelButton} onClick={() => navigate("/")}>
                        Cancel
                    </button>
                </section>
            </main>
        </CommonLayout>
    );
};
