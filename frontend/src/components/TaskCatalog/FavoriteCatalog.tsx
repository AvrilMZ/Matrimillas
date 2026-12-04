import { FavoriteTaskDTO } from "@/api/schemas";

import styles from "./TaskCatalog.module.css";

type FavoriteCatalogProps = {
  favorites: FavoriteTaskDTO[];
  isPending: boolean;
  onSelect: (favorite: FavoriteTaskDTO) => void;
};

export const FavoriteCatalog = ({ favorites, isPending, onSelect }: FavoriteCatalogProps) => {
  if (isPending) return <p className={styles.empty}>Loading favorites...</p>;

  if (favorites.length === 0) {
    return (
      <p className={styles.empty}>
        You have no favorite tasks yet. Mark a task with ☆ in the task list to reuse it here.
      </p>
    );
  }

  return (
    <ul className={styles.list}>
      {favorites.map((favorite) => (
        <li key={favorite.taskId}>
          <button type="button" onClick={() => onSelect(favorite)}>
            <span className={`${styles.templateIcon} ${styles.favoriteIcon}`}>★</span>
            <span className={styles.templateContent}>
              <strong>{favorite.title}</strong>
              <span>{favorite.categoryName}</span>
            </span>
            <span className={styles.templateArrow} aria-hidden="true">
              ›
            </span>
          </button>
        </li>
      ))}
    </ul>
  );
};
