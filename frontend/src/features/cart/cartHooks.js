import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";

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

export function useRemoveItem() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (productId) => request("DELETE", `/api/cart/items/${productId}`),
    onSuccess: (cart) => queryClient.setQueryData(CART, cart),
  });
}
