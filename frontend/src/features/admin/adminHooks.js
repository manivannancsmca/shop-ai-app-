import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";
import { WAITING } from "../orders/orderHooks.js";

/** @param {string} text the parameters, for example "status=CONFIRMED&page=1" */
export function adminListQuery(path, text) {
  return { queryKey: ["admin", "list", path, text], queryFn: () => request("GET", `${path}?${text}`) };
}

/**
 * One page of a list.
 * @param {string} path for example "/api/admin/orders"
 * @param {URLSearchParams} [params] for example status=CONFIRMED&page=1
 * @param {(list: object) => boolean} [isWaiting] true: something will change soon, so ask again every 2 seconds
 */
export function useAdminList(path, params = "", isWaiting = () => false) {
  return useQuery({
    ...adminListQuery(path, params.toString()),
    placeholderData: keepPreviousData, // keep the old list until the new one is there
    refetchInterval: (query) => (query.state.data && isWaiting(query.state.data) ? 2000 : false),
  });
}

/**
 * Sends a change to the server. After that, all lists, the open order and the open customer are loaded again.
 * @param {string} method "POST" or "PUT"
 * @param {string} path
 * @param {(answer: object) => void} [onSuccess]
 */
export function useAdminChange(method, path, onSuccess) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (body) => request(method, path, body),
    onSuccess,
    // Also after an error: maybe somebody else changed the same thing
    onSettled: () => {
      queryClient.invalidateQueries({ queryKey: ["admin", "list"] });
      queryClient.invalidateQueries({ queryKey: ["admin", "order"] });
      queryClient.invalidateQueries({ queryKey: ["admin", "customer"] });
    },
  });
}

/** The numbers for the dashboard and the sales report. @param {{from: string, to: string}} period */
export function useSalesReport({ from, to }) {
  return useAdminList("/api/admin/reports/sales", new URLSearchParams({ from, to }));
}

/** @param {{from: string, to: string}} period */
export function useReturnReport({ from, to }) {
  return useAdminList("/api/admin/reports/returns", new URLSearchParams({ from, to }));
}

/** These orders change after a few seconds, but order-service sends no event for it. So useLiveOrders does not hear about it. */
const CHANGES_SOON = ["PLACED", "REFUND_PENDING"];

/**
 * One page of the order list.
 * With a text, it is a POST and not a GET, for the same reason as in useCustomers: the text can be a name.
 * @param {{text: string, status: string, isStuck: boolean, delivery: {windowId: string, day: string} | null,
 *   page: number, size: number, options?: object}} filter with "delivery", the others do not count.
 *   options: the days and the order, see useListAddress
 */
export function useOrders({ text, status, isStuck, delivery, page, size, options }) {
  return useQuery({
    queryKey: ["admin", "list", "orders", text, status, isStuck, delivery, page, size, options],
    queryFn: () => {
      if (delivery) {
        return request("GET", `/api/admin/orders/deliveries?${new URLSearchParams({ ...delivery, page, size })}`);
      }
      if (text && !isStuck) {
        return request("POST", "/api/admin/orders/search", { text, status: status || null, page, size, ...options });
      }
      const params = new URLSearchParams({ page, size, ...options });
      if (status && !isStuck) params.set("status", status);
      return request("GET", `/api/admin/orders${isStuck ? "/stuck" : ""}?${params}`);
    },
    placeholderData: keepPreviousData,
    refetchInterval: (query) =>
      query.state.data?.orders.some((order) => CHANGES_SOON.includes(order.status)) ? 5000 : false,
  });
}

/**
 * One page of the payments, and the sums of all pages. POST, for the same reason as in useCustomers.
 * @param {{text: string, status: string, customerId: string | null, page: number, size: number, options: object}} filter
 *   options: see useListAddress
 * @param {(list: object) => boolean} isWaiting true: a refund will be done soon, so ask again every 2 seconds
 */
export function usePayments({ text, status, customerId, page, size, options }, isWaiting) {
  return useQuery({
    queryKey: ["admin", "list", "payments", text, status, customerId, page, size, options],
    queryFn: () =>
      request("POST", "/api/admin/payments/search", { text, status: status || null, customerId, page, size, ...options }),
    placeholderData: keepPreviousData,
    refetchInterval: (query) => (query.state.data && isWaiting(query.state.data) ? 2000 : false),
  });
}

export function usePaymentSums({ text, status, customerId, options: { from, to, minPrice, maxPrice } }, isRefundOpen) {
  return useQuery({
    queryKey: ["admin", "list", "payment-sums", text, status, customerId, from, to, minPrice, maxPrice],
    queryFn: () =>
      request("POST", "/api/admin/payments/search/sums", { text, status: status || null, customerId, from, to, minPrice, maxPrice }),
    placeholderData: keepPreviousData,
    refetchInterval: isRefundOpen ? 2000 : false,
  });
}

export function useAdminOrder(id) {
  return useQuery({
    queryKey: ["admin", "order", id],
    queryFn: () => request("GET", `/api/admin/orders/${encodeURIComponent(id)}`),
    refetchInterval: (query) => (WAITING.includes(query.state.data?.status) ? 2000 : false),
  });
}

/** What the customer and our team wrote about this question before. It is only asked for a question that is not the first one. */
export function useConversation(question) {
  return useQuery({
    queryKey: ["admin", "list", "conversation", question.id],
    queryFn: () => request("GET", `/api/admin/support-requests/${question.id}/conversation`),
    enabled: Boolean(question.firstId),
  });
}

/**
 * One page of the questions of the customers. With a text, it is a POST, for the same reason as in useCustomers.
 * @param {{text: string, status: string, page: number, size: number, options: object}} address
 */
export function useQuestions({ text, status, page, size, options }) {
  return useQuery({
    queryKey: ["admin", "list", "questions", text, status, page, size, options],
    queryFn: () => {
      if (text) {
        return request("POST", "/api/admin/support-requests/search", { text, status: status || null, page, size, ...options });
      }
      const params = new URLSearchParams({ page, size, ...options });
      if (status) params.set("status", status);
      return request("GET", `/api/admin/support-requests?${params}`);
    },
    placeholderData: keepPreviousData,
  });
}

/** POST and not GET: the text can be an email, and it must not be in the address of a call. Addresses are in the logs. */
export function useCustomers(text, onlyBlocked, page, size = 20, options = {}) {
  return useQuery({
    queryKey: ["admin", "list", "customers", text, onlyBlocked, page, size, options],
    queryFn: () => request("POST", "/api/admin/customers/search", { text, onlyBlocked, page, size, ...options }),
    placeholderData: keepPreviousData,
  });
}

export function useCustomer(id) {
  return useQuery({
    queryKey: ["admin", "customer", id],
    queryFn: () => request("GET", `/api/admin/customers/${encodeURIComponent(id)}`),
  });
}

const productKey = (id) => ["admin", "product", String(id)];

/**
 * The product for the edit page. It is loaded once and never again in the background. Otherwise we would
 * get the new version number of another admin, and overwrite that change with the old values in our form.
 */
export function useAdminProduct(id) {
  return useQuery({
    queryKey: productKey(id),
    queryFn: () => request("GET", `/api/admin/products/${encodeURIComponent(id)}`),
    staleTime: Infinity,
    gcTime: 0, // forget it when the page closes
  });
}

/** Changes a product. The answer has the new version number, which we need for the next change. */
export function useProductChange(method, product, action = "") {
  const queryClient = useQueryClient();
  return useAdminChange(method, `/api/admin/products/${product.id}${action}`, (changed) =>
    queryClient.setQueryData(productKey(product.id), changed),
  );
}

export function useCategories() {
  return useQuery({ queryKey: ["admin", "categories"], queryFn: () => request("GET", "/api/admin/categories") });
}

/**
 * The customers search in Elasticsearch, which gets our change a few seconds later.
 * Returns true when the change has arrived there.
 */
export function useIsInSearch(product) {
  const { data } = useQuery({
    queryKey: ["admin", "search-version", product.id, product.version],
    queryFn: () => readSearchVersion(product.id),
    enabled: product.status === "PUBLISHED",
    refetchInterval: (query) => (query.state.data >= product.version ? false : 2000),
  });
  return data >= product.version;
}

async function readSearchVersion(id) {
  try {
    return (await request("GET", `/api/products/${id}`)).version;
  } catch (error) {
    if (error.status === 404) {
      return -1; // just published, the search does not know it yet
    }
    throw error;
  }
}

const documentKey = (id) => ["admin", "document", String(id)];

/** The document for the edit page: { document, text }. Loaded only once, for the same reason as the product. */
export function useAdminDocument(id) {
  return useQuery({
    queryKey: documentKey(id),
    queryFn: () => request("GET", `/api/admin/knowledge/documents/${encodeURIComponent(id)}`),
    staleTime: Infinity,
    gcTime: 0,
  });
}

export function useDocumentChange(method, document, action = "") {
  const queryClient = useQueryClient();
  return useAdminChange(method, `/api/admin/knowledge/documents/${document.id}${action}`, (changed) =>
    // The text stays in the form, so we need only the new version numbers
    queryClient.setQueryData(documentKey(document.id), (old) => ({ ...old, document: changed })),
  );
}

/** After "publish", the server needs some seconds to bring the document to the search. */
export function useIsDocumentInSearch(document) {
  const { data } = useQuery({
    queryKey: ["admin", "document-in-search", document.id, document.publishedVersion],
    queryFn: async () => (await request("GET", `/api/admin/knowledge/documents/${document.id}`)).document.inSearch,
    initialData: document.inSearch,
    staleTime: Infinity,
    gcTime: 0, // hide and publish again: do not remember the old answer
    refetchInterval: (query) => (query.state.data ? false : 2000),
  });
  return data;
}

const AI_SETTINGS = ["admin", "ai-settings"];

/** Loaded only once, for the same reason as the product. */
export function useAiSettings() {
  return useQuery({
    queryKey: AI_SETTINGS,
    queryFn: () => request("GET", "/api/admin/ai/settings"),
    staleTime: Infinity,
    gcTime: 0,
  });
}

export function useAiSettingsChange() {
  const queryClient = useQueryClient();
  return useAdminChange("PUT", "/api/admin/ai/settings", (changed) => queryClient.setQueryData(AI_SETTINGS, changed));
}

/** Somebody else changed the settings. This removes the form, and shows a new one with the new values. */
export function useReloadAiSettings() {
  const queryClient = useQueryClient();
  return () => queryClient.resetQueries({ queryKey: AI_SETTINGS });
}
