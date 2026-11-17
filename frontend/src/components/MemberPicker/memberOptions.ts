export type MemberOption = {
  username: string;
  displayName?: string;
};

/**
 * Combina los miembros del grupo (que solo traen username) con los display names
 * que expone el leaderboard. Si el leaderboard no cargó, se muestran sin display name.
 */
export const toMemberOptions = (
  members: Array<{ username?: string }>,
  profiles: Array<{ username?: string; displayName?: string }> = [],
): MemberOption[] => {
  const displayNames = new Map(profiles.map((profile) => [profile.username, profile.displayName]));
  return members.flatMap((member) =>
    member.username ? [{ username: member.username, displayName: displayNames.get(member.username) }] : [],
  );
};

export const matchesMember = (member: MemberOption, query: string) => {
  const needle = query.trim().toLowerCase();
  if (!needle) return true;
  return (
    member.username.toLowerCase().includes(needle) || (member.displayName ?? "").toLowerCase().includes(needle)
  );
};
