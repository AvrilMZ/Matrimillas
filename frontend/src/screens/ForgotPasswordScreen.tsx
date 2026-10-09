import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { ForgotPassword } from "@/components/ForgotPassword/ForgotPassword";
import { orvalFetcher } from "@/orval-fetcher";
import { useForgotPassword } from "@/api/model";

export const ForgotPasswordScreen = () => {
    const { mutate, error } = useForgotPassword({
        fetcher: orvalFetcher,
        mutation: {
            onSuccess: () => {
                // Redirigir al usuario o confirmar envío
            },
        },
    });

    return (
        <CommonLayout>
            <ForgotPassword
                onSubmit={(data) => mutate({ data })}
                submitError={error ? new Error(error?.info?.title ?? "Error al procesar la solicitud") : null}
            />
        </CommonLayout>
    );
};