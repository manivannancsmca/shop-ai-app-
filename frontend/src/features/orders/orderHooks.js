import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";

export function useOrders(page) {
  return useQuery({
    queryKey: ["orders", "list", page],
    queryFn: () => request("GET", `/api/orders?page=${page}&size=10`),
  });
}

/** Something will happen soon in these statuses, so we ask the server often. */
export const WAITING = ["PLACED", "STOCK_RESERVED", "REFUND_PENDING"];

export function useOrder(id) {
  return useQuery({
    queryKey: ["orders", id],
    queryFn: () => request("GET", `/api/orders/${encodeURIComponent(id)}`),
    refetchInterval: (query) => (WAITING.includes(query.state.data?.status) ? 2000 : false),
  });
}

export function useCancelOrder(id) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => request("POST", `/api/orders/${encodeURIComponent(id)}/cancellation`),
    // Load the order again also after an error: maybe it was shipped in the meantime
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["orders"] }),
  });
}

/** Sends the customer to the payment page of the provider. */
export function useStartPayment(id) {
  return useMutation({
    mutationFn: () => request("POST", `/api/payments/orders/${encodeURIComponent(id)}/start`),
    // payment-service can be a moment behind order-service, so 404 means "not yet"
    retry: (count, error) => error.status === 404 && count < 5,
    retryDelay: 1000,
    onSuccess: ({ paymentUrl }) => window.location.assign(paymentUrl),
  });
}
