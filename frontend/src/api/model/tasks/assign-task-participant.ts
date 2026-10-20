type TaskParticipantAssignmentError = Error & { info?: unknown; status?: number };

export const assignTaskParticipant = async (
  taskId: number,
  username?: string,
  fetcher: typeof globalThis.fetch = fetch,
): Promise<void> => {
  const url = `${window._env_.baseApiUrl || import.meta.env.VITE_BASE_API_URL}/tasks/${taskId}/participants`;
  const response = await fetcher(url, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(username ? { username } : {}),
  });

  if (!response.ok) {
    const info: unknown = await response.json();
    const detail =
      info && typeof info === "object" && "detail" in info && typeof info.detail === "string"
        ? info.detail
        : "Could not assign participant.";
    const error: TaskParticipantAssignmentError = Object.assign(new Error(detail), {
      info,
      status: response.status,
    });
    throw error;
  }
};
