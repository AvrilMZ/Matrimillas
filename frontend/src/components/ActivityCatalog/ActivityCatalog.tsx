import { useGetCatalog } from "@/api/model";
import { orvalFetcher } from "@/orval-fetcher";

export const Catalog = () => {
  const { data } = useGetCatalog({ fetcher: orvalFetcher });
  const catalog = data?.data ?? [];

  const activity = catalog.map((activity) => (
    <li key={activity.name}>
      <strong>{activity.name}</strong>
      <p>{activity.description}</p>
    </li>
  ));

  return <ul>{activity}</ul>;
};
