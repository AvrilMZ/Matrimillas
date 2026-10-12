import { useLocation, useParams } from "wouter";

import { useGetCategories } from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { orvalFetcher } from "@/orval-fetcher";

export const GroupConfigScreen = () => {
  const [, navigate] = useLocation();
  const { id } = useParams();
  const groupId = Number(id);
  const categoriesQuery = useGetCategories(groupId, { fetcher: orvalFetcher });

  return (
    <CommonLayout>
      <h1>Group Config</h1>
      <div role="tablist" aria-label="Group configuration sections">
        <button type="button" role="tab" aria-selected="true">
          Categories
        </button>
      </div>
      <section aria-labelledby="categories-heading">
        <h2 id="categories-heading">Categories</h2>
        <button type="button" onClick={() => navigate(`/groups/${id}/config/categories/new`)}>
          Add category
        </button>
        <QueryBoundary query={categoriesQuery}>
          {(data) =>
            data.data.length === 0 ? (
              <p>No categories configured yet.</p>
            ) : (
              <ul>
                {data.data.map((category) => (
                  <li key={category.name}>
                    <span>{category.name}</span>
                    <button
                      type="button"
                      onClick={() =>
                        navigate(`/groups/${id}/config/categories/${encodeURIComponent(category.name)}/edit`)
                      }
                    >
                      Edit
                    </button>
                  </li>
                ))}
              </ul>
            )
          }
        </QueryBoundary>
      </section>
    </CommonLayout>
  );
};
