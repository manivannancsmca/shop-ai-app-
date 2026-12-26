import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";
import { useDelayed } from "../../shared/useDelayed.js";

const OPTIONS = { placeholderData: keepPreviousData, staleTime: 60_000, retry: false };

/**
 * Products and customers for the search box at the top. Both searches also find words with a typing mistake.
 * If one of them does not work, only its suggestions are missing.
 * @param {string} typed what the admin has typed until now
 * @returns {{text: string, icon: string, note: string}[]}
 */
export function useAdminSuggestions(typed) {
  const text = useDelayed(typed.trim());
  const isOrderNumber = /^kd-\d+$/i.test(text);
  const enabled = text.length >= 2 && !isOrderNumber;

  const products = useQuery({
    ...OPTIONS,
    enabled,
    queryKey: ["admin", "suggestions", "products", text],
    queryFn: () => request("GET", `/api/admin/products?${new URLSearchParams({ q: text, size: 5 })}`),
  });
  // POST and not GET, because the text can be a name (see useCustomers)
  const customers = useQuery({
    ...OPTIONS,
    enabled,
    queryKey: ["admin", "suggestions", "customers", text],
    queryFn: () => request("POST", "/api/admin/customers/search", { text, onlyBlocked: false, page: 0, size: 3 }),
  });

  if (isOrderNumber) {
    return [{ text: text.toUpperCase(), icon: "truck", note: "Open order" }];
  }
  if (!enabled) {
    return [];
  }
  // Two customers can have the same name. One row is enough, because the search shows both
  const names = new Set(customers.data?.customers.map((customer) => customer.fullName));
  return [
    ...(products.data?.products ?? []).map((product) => ({ text: product.name, icon: "box", note: "Product" })),
    ...[...names].map((name) => ({ text: name, icon: "user", note: "Customer" })),
  ];
}
