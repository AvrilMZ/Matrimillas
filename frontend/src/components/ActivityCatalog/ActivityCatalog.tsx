import { useGetCatalog } from "@/api/model";
import { ActivityDTO } from "@/api/schemas";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./ActivityCatalog.module.css";

export const Catalog = ({ onSelect }: { onSelect: (activity: ActivityDTO) => void }) => {
  const { data } = useGetCatalog({ fetcher: orvalFetcher });
  const catalog = data?.data ?? [];

  const catalogActivity = catalog.map((activity) => (
    <li key={activity.name}>
      <button onClick={() => onSelect(activity)}>
        <strong>{activity.name}</strong>
        <p>{activity.description}</p>
      </button>
    </li>
  ));

  return <ul className={styles.list}>{catalogActivity}</ul>;
};
