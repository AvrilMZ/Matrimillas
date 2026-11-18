import { useLocation, useParams } from "wouter";

import { useGetCategories } from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { DebtLimitSettings } from "@/components/DebtLimitSettings/DebtLimitSettings";
import { DeleteCategoryButton } from "@/components/DeleteCategoryButton/DeleteCategoryButton";
import { PointsValiditySettings } from "@/components/PointsValiditySettings/PointsValiditySettings";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupConfigScreen.module.css";

export const GroupConfigScreen = () => {
  const [, navigate] = useLocation();
  const { id } = useParams();
  const groupId = Number(id);
  const categoriesQuery = useGetCategories(groupId, { fetcher: orvalFetcher });

  return (
    <CommonLayout>
      <main className={styles.container}>
        <p className={styles.eyebrow}>Settings</p>
        <h1 className={styles.title}>Settings</h1>
        <div className={styles.tabs} role="tablist" aria-label="Group configuration sections">
          <button className={styles.tab} type="button" role="tab" aria-selected="true">
            Categories
          </button>
        </div>
        <section className={styles.card} aria-labelledby="categories-heading">
          <div className={styles.sectionHeader}>
            <div>
              <h2 id="categories-heading">Categories</h2>
              <p>Organize the tasks available to your group.</p>
            </div>
            <button
              className={styles.primaryButton}
              type="button"
              onClick={() => navigate(`/groups/${id}/config/categories/new`)}
            >
              Add category
            </button>
          </div>
          <QueryBoundary query={categoriesQuery}>
            {(data) =>
              data.data.length === 0 ? (
                <p className={styles.empty}>No categories configured yet.</p>
              ) : (
                <ul className={styles.list}>
                  {data.data.map((category) => (
                    <li className={styles.item} key={category.name}>
                      <span>{category.name}</span>
                      <div className={styles.itemActions}>
                        <button
                          className={styles.secondaryButton}
                          type="button"
                          onClick={() =>
                            navigate(`/groups/${id}/config/categories/${encodeURIComponent(category.name)}/edit`)
                          }
                        >
                          Edit
                        </button>
                        <DeleteCategoryButton groupId={groupId} categoryName={category.name} />
                      </div>
                    </li>
                  ))}
                </ul>
              )
            }
          </QueryBoundary>
        </section>
        <div style={{ marginTop: "1rem" }}>
          <DebtLimitSettings groupId={groupId} />
        </div>
        <div style={{ marginTop: "1rem" }}>
          <PointsValiditySettings groupId={groupId} />
        </div>
      </main>
    </CommonLayout>
  );
};
