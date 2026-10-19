
import { useState } from "react";
import { useLocation, useParams } from "wouter";
import {
    useGetMembers,
    useGetUser,
    useInvite,
} from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { orvalFetcher } from "@/orval-fetcher";

export const GroupInvitationScreen = () => {
    const [, navigate] = useLocation();
    const { id } = useParams();

    const groupId = Number(id);

    const [recipientName, setRecipientName] = useState("");
    const [permissionError, setPermissionError] = useState(false);

    const membersQuery = useGetMembers(groupId, {
        fetcher: orvalFetcher,
    });

    const userQuery = useGetUser({
        fetcher: orvalFetcher,
    });

    const inviteMutation = useInvite({
        fetcher: orvalFetcher,
    });

    if (!Number.isInteger(groupId) || groupId <= 0) {
        return (
            <CommonLayout>
                <h1>Invitar miembro</h1>
                <p role="alert">El identificador del grupo no es válido.</p>
            </CommonLayout>
        );
    }

    return (
        <CommonLayout>
            <h1>Invitar miembro</h1>
            <p>
                Invitá a una persona al grupo mediante su nombre de usuario
                o correo electrónico.
            </p>

            <QueryBoundary query={membersQuery}>
                {(response) => {
                    const members = response.data;
                    const currentUsername = userQuery.data?.data.username;

                    const currentMember = members.find(
                        (member) =>
                            member.username === currentUsername &&
                            member.role === "ADMIN",
                    );

                    const isAdmin = currentMember !== undefined;

                    if (!isAdmin) {
                        return (
                            <section>
                                <p role="alert">
                                    No tenés permisos para invitar miembros a este grupo.
                                </p>

                                <button
                                    type="button"
                                    onClick={() => navigate(`/groups/${id}`)}
                                >
                                    Volver al grupo
                                </button>
                            </section>
                        );
                    }

                    const handleSubmit = (
                        event: React.FormEvent<HTMLFormElement>,
                    ) => {
                        event.preventDefault();
                        setPermissionError(false);

                        const recipient = recipientName.trim();

                        if (!recipient || inviteMutation.isPending) {
                            return;
                        }

                        inviteMutation.mutate(
                            {
                                groupId,
                                data: {
                                    recipientName: recipient,
                                },
                            },
                            {
                                onSuccess: () => {
                                    setRecipientName("");
                                },
                                onError: (error) => {
                                    if (error.status === 403) {
                                        setPermissionError(true);
                                    }
                                },
                            },
                        );
                    };

                    return (
                        <section aria-labelledby="invitation-heading">
                            <h2 id="invitation-heading">Nueva invitación</h2>

                            <form onSubmit={handleSubmit}>
                                <div>
                                    <label htmlFor="recipientName">
                                        Nombre de usuario o correo electrónico
                                    </label>

                                    <input
                                        id="recipientName"
                                        name="recipientName"
                                        type="text"
                                        autoComplete="off"
                                        value={recipientName}
                                        onChange={(event) =>
                                            setRecipientName(event.target.value)
                                        }
                                        placeholder="usuario o correo@ejemplo.com"
                                        required
                                        disabled={inviteMutation.isPending}
                                    />
                                </div>

                                <button
                                    type="submit"
                                    disabled={
                                        !recipientName.trim() ||
                                        inviteMutation.isPending
                                    }
                                >
                                    {inviteMutation.isPending
                                        ? "Enviando..."
                                        : "Enviar invitación"}
                                </button>
                            </form>

                            {inviteMutation.isSuccess && (
                                <p role="status">
                                    La invitación fue enviada correctamente.
                                </p>
                            )}

                            {inviteMutation.isError && (
                                <p role="alert">
                                    {getInviteErrorMessage(
                                        inviteMutation.error,
                                        permissionError,
                                    )}
                                </p>
                            )}

                            <button
                                type="button"
                                onClick={() => navigate(`/groups/${id}`)}
                            >
                                Volver al grupo
                            </button>
                        </section>
                    );
                }}
            </QueryBoundary>
        </CommonLayout>
    );
};

function getInviteErrorMessage(
    error: { status?: number; info?: unknown },
    permissionError: boolean,
): string {
    if (permissionError || error.status === 403) {
        return "No tenés permisos para invitar miembros.";
    }

    if (error.status === 404) {
        return "No se encontró el grupo o el usuario.";
    }

    if (error.status === 409) {
        return "El usuario ya pertenece al grupo o tiene una invitación pendiente.";
    }

    if (typeof error.info === "string") {
        return error.info;
    }

    if (
        error.info &&
        typeof error.info === "object" &&
        "detail" in error.info
    ) {
        return String(error.info.detail);
    }

    return "No se pudo enviar la invitación. Intentá nuevamente.";
}
