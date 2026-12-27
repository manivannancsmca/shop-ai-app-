import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";

/**
 * One page of the reviews that everybody can see, and the average rating.
 * @param {"NEWEST_FIRST"|"BEST_FIRST"|"WORST_FIRST"} sort
 */
export function useReviews(productId, sort, page) {
  return useQuery({
    queryKey: ["reviews", productId, sort, page],
    queryFn: () => request("GET", `/api/reviews?productId=${productId}&sort=${sort}&page=${page}`),
    placeholderData: keepPreviousData,
  });
}

/**
 * The stars for some products, as a map: product id -> { averageRating, reviewCount }.
 * A product without reviews is missing. The map is undefined while it is loading, or if it does not work.
 * @param {number[]} productIds
 */
export function useRatings(productIds) {
  const ids = productIds.join(",");
  const { data } = useQuery({
    queryKey: ["ratings", ids],
    queryFn: () => request("GET", `/api/reviews/ratings?productIds=${ids}`),
    enabled: productIds.length > 0,
  });
  return data && new Map(data.map((rating) => [rating.productId, rating]));
}

/** The review of the customer who is signed in: { canReview, rating, text, status }. */
export function useOwnReview(productId) {
  return useQuery({
    queryKey: ["own-review", productId],
    queryFn: () => request("GET", `/api/reviews/mine?productId=${productId}`),
  });
}

export function useSaveReview(productId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ rating, text }) => request("PUT", "/api/reviews/mine", { productId, rating, text }),
    onSuccess: (ownReview) => {
      queryClient.setQueryData(["own-review", productId], ownReview);
      queryClient.invalidateQueries({ queryKey: ["reviews", productId] });
      queryClient.invalidateQueries({ queryKey: ["ratings"] });
    },
  });
}

export function useDeleteReview(productId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => request("DELETE", `/api/reviews/mine?productId=${productId}`),
    onSuccess: () => {
      // The customer can write a new one. If the shop had hidden the old one, the new one is hidden too
      queryClient.setQueryData(["own-review", productId], (old) => ({ canReview: true, status: old?.status === "HIDDEN" ? "HIDDEN" : null }));
      queryClient.invalidateQueries({ queryKey: ["reviews", productId] });
      queryClient.invalidateQueries({ queryKey: ["ratings"] });
    },
    // Maybe the shop has hidden the review in the meantime
    onError: () => queryClient.invalidateQueries({ queryKey: ["own-review", productId] }),
  });
}
