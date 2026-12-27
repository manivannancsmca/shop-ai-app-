import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";
import { useAuth } from "../auth/AuthProvider.jsx";
import { countStep } from "../visits/visits.js";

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

/**
 * Puts one piece of each product into the cart, and takes it off the wishlist.
 * The answer is { moved, isCartFull }: how many products went to the cart, and if others did not fit.
 */
export function useMoveAll() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: async (items) => {
      const cart = await request("GET", "/api/cart");
      let moved = 0;
      let isCartFull = false;

      // One after the other, because each answer is the whole cart or the whole wishlist
      for (const { productId } of items) {
        // If the product is already in the cart, its quantity stays the same
        const isInCart = cart.items.some((item) => item.productId === productId);
        if (!isInCart) {
          if (isCartFull) continue;
          try {
            const newCart = await request("PUT", `/api/cart/items/${productId}`, { quantity: 1 });
            queryClient.setQueryData(["cart"], newCart);
            countStep("ADD_TO_CART");
          } catch (error) {
            if (error.code === "CART_FULL") {
              isCartFull = true;
              continue;
            }
            // Nobody sells this product any more. It stays on the wishlist
            if (error.status === 404 || error.code === "PRODUCT_NOT_AVAILABLE") continue;
            throw error;
          }
        }
        const wishlist = await request("DELETE", `/api/wishlist/items/${productId}`);
        queryClient.setQueryData(WISHLIST, wishlist);
        moved++;
      }
      return { moved, isCartFull };
    },
  });
}
