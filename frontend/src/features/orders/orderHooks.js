import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";

/** Something will happen soon in these statuses, so we ask the server often. */
export const WAITING = ["PLACED", "STOCK_RESERVED", "REFUND_PENDING"];

export function useOrders(page) {
  return useQuery({
    queryKey: ["orders", "list", page],
    queryFn: () => request("GET", `/api/orders?page=${page}&size=10`),
    placeholderData: keepPreviousData, // keep the old list until the new one is there
    refetchInterval: (query) =>
      query.state.data?.orders.some((order) => WAITING.includes(order.status)) ? 5000 : false,
  });
}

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

/** The returns of one order: { returnUntil, returns }. */
export function useReturns(orderId) {
  return useQuery({
    queryKey: ["returns", orderId],
    queryFn: () => request("GET", `/api/orders/${orderId}/returns`),
    refetchInterval: (query) => (query.state.data?.returns.some(isRefundPending) ? 2000 : false),
  });
}

/** For a short time only: the money is sent a few seconds after the parcel arrived. */
export const isRefundPending = (orderReturn) => orderReturn.status === "REFUND_PENDING";

export function useRequestReturn(orderId, onSuccess) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => request("POST", `/api/orders/${orderId}/returns`, body),
    onSuccess,
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["returns", orderId] }),
  });
}

/** The customer gave the parcel to a courier, or corrects the number. */
export function useSendReturn({ orderId, id }, onSuccess) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (parcel) => request("PUT", `/api/orders/${orderId}/returns/${id}/parcel`, parcel),
    onSuccess,
    // Also after an error: maybe the parcel arrived in the meantime
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["returns", orderId] }),
  });
}

export function useCancelReturn(orderId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (returnId) => request("DELETE", `/api/orders/${orderId}/returns/${returnId}`),
    // Also after an error: maybe the parcel arrived in the meantime
    onSettled: () => queryClient.invalidateQueries({ queryKey: ["returns", orderId] }),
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

/**
 * The delivery times for a PIN code: { city, slots }. city is null outside the big cities.
 * @param {string} pinCode empty: the customer has not written it yet
 */
export function useDeliveryTimes(pinCode) {
  return useQuery({
    queryKey: ["delivery-times", pinCode],
    queryFn: () => request("GET", `/api/delivery-slots?pinCode=${pinCode}`),
    enabled: pinCode !== "",
    placeholderData: keepPreviousData, // after a small correction of the PIN code, the list does not jump
    gcTime: 0, // always ask again, because a time can be full
  });
}

/**
 * What the coupon does for this cart. When the cart changes, we ask the server again.
 * @param {string | null} code null: the customer has no coupon
 * @param {{ productId: number, quantity: number }[]} items the server needs them, because a coupon can be for one category
 */
export function useCoupon(code, items) {
  return useQuery({
    queryKey: ["orders", "coupon", code, items],
    queryFn: () => request("POST", `/api/coupons/${encodeURIComponent(code)}/preview`, { items }),
    enabled: code !== null,
    retry: false,
    gcTime: 0, // always ask again, because a coupon can be used up
  });
}
