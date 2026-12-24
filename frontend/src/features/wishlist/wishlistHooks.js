import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";
import { useAuth } from "../auth/AuthProvider.jsx";

const WISHLIST = ["wishlist"];

/** Only for signed-in customers. For everybody else, "data" stays empty. */
export function useWishlist() {
  const { isSignedIn } = useAuth();
  return useQuery({ queryKey: WISHLIST, queryFn: () => request("GET", "/api/wishlist"), enabled: isSignedIn });
}

/** @param {string} method "PUT" adds the product, "DELETE" removes it. The server answers with the new list. */
export function useWishlistChange(method) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (productId) => request(method, `/api/wishlist/items/${productId}`),
    onSuccess: (wishlist) => queryClient.setQueryData(WISHLIST, wishlist),
  });
}
