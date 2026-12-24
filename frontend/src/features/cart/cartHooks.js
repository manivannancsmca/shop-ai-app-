import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";
import { countStep } from "../visits/visits.js";

const CART = ["cart"];

export function useCart() {
  return useQuery({ queryKey: CART, queryFn: () => request("GET", "/api/cart") });
}

/** Adds a product or changes its quantity. The server answers with the new cart. */
export function useSetQuantity() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ productId, quantity }) => request("PUT", `/api/cart/items/${productId}`, { quantity }),
    onSuccess: (cart) => queryClient.setQueryData(CART, cart),
  });
}

/** For the "Add to cart" buttons. A customer can buy at most 10 of each product. */
export function useAddToCart(productId) {
  const { data: cart } = useCart();
  const saveQuantity = useSetQuantity();
  const inCart = cart?.items.find((item) => item.productId === productId)?.quantity ?? 0;

  function add(quantity) {
    // The API sets the new quantity, so we add the number that is already in the cart
    saveQuantity.mutate(
      { productId, quantity: Math.min(inCart + quantity, 10) },
      { onSuccess: () => countStep("ADD_TO_CART") },
    );
  }

  return {
    add,
    inCart,
    isFull: inCart >= 10,
    canAdd: Boolean(cart) && inCart < 10 && !saveQuantity.isPending,
    error: saveQuantity.error,
  };
}

export function useRemoveItem() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (productId) => request("DELETE", `/api/cart/items/${productId}`),
    onSuccess: (cart) => queryClient.setQueryData(CART, cart),
  });
}
