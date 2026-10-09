import { Link } from "wouter";

import { useGetGroups } from "@/api/model";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { orvalFetcher } from "@/orval-fetcher";

export const GroupList = () => {
  const groupsQuery = useGetGroups(
    { filter: {} },
    { fetcher: orvalFetcher },
  );

  return (
    <QueryBoundary query={groupsQuery}>
      {(response) => {
        const groups = response.data;

        if (groups.length === 0) {
          return <p>You are not a member of any groups yet.</p>;
        }

        return (
          <ul>
            {groups.map((group) => (
              <li key={group.id}>
                {group.id === undefined ? (
                  <span>{group.name}</span>
                ) : (
                  <Link href={`/groups/${group.id}`}>{group.name}</Link>
                )}
              </li>
            ))}
          </ul>
        );
      }}
    </QueryBoundary>
  );
};
