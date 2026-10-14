import { Link } from "wouter";

import { useGetGroups } from "@/api/model";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupList.module.css";

export const GroupList = () => {
  const groupsQuery = useGetGroups(
    {},
    { fetcher: orvalFetcher },
  );

  return (
    <section className={styles.container} aria-label="My groups">
      <QueryBoundary query={groupsQuery}>
        {(response) => {
          const groups = response.data;

          if (groups.length === 0) {
            return <p className={styles.emptyState}>You are not a member of any groups yet.</p>;
          }

          return (
            <ul className={styles.list}>
              {groups.map((group) => (
                <li className={styles.card} key={group.id}>
                  {group.id === undefined ? (
                    <span className={styles.groupName}>{group.name}</span>
                  ) : (
                    <Link className={styles.groupLink} href={`/groups/${group.id}`}>
                      <span className={styles.groupName}>{group.name}</span>
                      <span className={styles.arrow} aria-hidden="true">
                        →
                      </span>
                    </Link>
                  )}
                </li>
              ))}
            </ul>
          );
        }}
      </QueryBoundary>
    </section>
  );
};
