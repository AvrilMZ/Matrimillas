import { useQueryClient } from "@tanstack/react-query";

import { getGetFavoritesQueryKey, useAddFavorite, useGetFavorites, useRemoveFavorite } from "@/api/model";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./FavoriteButton.module.css";

type FavoriteButtonProps = {
  groupId: number;
  taskId: number;
};

export const FavoriteButton = ({ groupId, taskId }: FavoriteButtonProps) => {
  const queryClient = useQueryClient();
  const { data } = useGetFavorites(groupId, { fetcher: orvalFetcher });
  const isFavorite = (data?.data ?? []).some((favorite) => favorite.taskId === taskId);

  const refreshFavorites = () => queryClient.invalidateQueries({ queryKey: getGetFavoritesQueryKey(groupId) });
  const addFavorite = useAddFavorite({ fetcher: orvalFetcher, mutation: { onSuccess: refreshFavorites } });
  const removeFavorite = useRemoveFavorite({ fetcher: orvalFetcher, mutation: { onSuccess: refreshFavorites } });

  const toggle = () => {
    if (isFavorite) {
      removeFavorite.mutate({ groupId, taskId });
    } else {
      addFavorite.mutate({ groupId, taskId });
    }
  };

  const label = isFavorite ? "Remove from favorites" : "Add to favorites";

  return (
    <button
      className={styles.star}
      type="button"
      data-active={isFavorite}
      aria-pressed={isFavorite}
      aria-label={label}
      title={label}
      disabled={addFavorite.isPending || removeFavorite.isPending}
      onClick={toggle}
    >
      {isFavorite ? "★" : "☆"}
    </button>
  );
};
