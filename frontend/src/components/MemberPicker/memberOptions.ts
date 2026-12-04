export type MemberOption = {
  username: string;
  displayName?: string;
};

/** Convierte los miembros del grupo en opciones del selector, sin combinar otras fuentes. */
export const toMemberOptions = (members: Array<{ username?: string; displayName?: string }>): MemberOption[] =>
  members.flatMap((member) =>
    member.username ? [{ username: member.username, displayName: member.displayName }] : [],
  );

export const matchesMember = (member: MemberOption, query: string) => {
  const needle = query.trim().toLowerCase();
  if (!needle) return true;
  return (
    member.username.toLowerCase().includes(needle) || (member.displayName ?? "").toLowerCase().includes(needle)
  );
};
