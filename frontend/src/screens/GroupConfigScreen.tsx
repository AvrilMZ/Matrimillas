import { useState } from "react";
import { useLocation, useParams } from "wouter";

import { useGetCategories } from "@/api/model";
//import { BonusRulesSection } from "@/components/BonusRulesSection/BonusRulesSection";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupConfigScreen.module.css";

export const GroupConfigScreen = () => {
  const [, navigate] = useLocation();
  const { id } = useParams();
  const groupId = Number(id);

  const [activeTab, setActiveTab] = useState<"categories" | "bonus-rules">("categories");
  const categoriesQuery = useGetCategories(groupId, { fetcher: orvalFetcher });

  return (
      <CommonLayout>
        <main className={styles.container}>
          <p className={styles.eyebrow}>Settings</p>
          <h1 className={styles.title}>Settings</h1>
          <div className={styles.tabs} role="tablist" aria-label="Group configuration sections">
            <button
                className={`${styles.tab} ${activeTab === "categories" ? styles.activeTab : ""}`}
                type="button"
                role="tab"
                aria-selected={activeTab === "categories"}
                onClick={() => setActiveTab("categories")}
            >
              Categories
            </button>
            <button
                className={`${styles.tab} ${activeTab === "bonus-rules" ? styles.activeTab : ""}`}
                type="button"
                role="tab"
                aria-selected={activeTab === "bonus-rules"}
                onClick={() => setActiveTab("bonus-rules")}
            >
              Bonus Rules
            </button>
          </div>
          {activeTab === "categories" && (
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
                                  <button
                                      className={styles.secondaryButton}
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
          )}
          {/*{activeTab === "bonus-rules" && <BonusRulesSection groupId={groupId} />}*/}
        </main>
      </CommonLayout>
  );
};