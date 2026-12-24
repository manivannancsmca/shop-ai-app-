import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";

/** One page of the reviews that everybody can see, and the average rating. */
export function useReviews(productId, page) {
  return useQuery({
    queryKey: ["reviews", productId, page],
    queryFn: () => request("GET", `/api/reviews?productId=${productId}&page=${page}`),
    placeholderData: keepPreviousData,
  });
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
    },
  });
}
