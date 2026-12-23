import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";

/**
 * @param {URLSearchParams} params for example q=laptop&sort=PRICE_LOW_TO_HIGH
 */
export function useProductSearch(params) {
  const text = params.toString();
  return useQuery({
    queryKey: ["products", "search", text],
    queryFn: () => request("GET", `/api/search/products?${text}`),
    placeholderData: keepPreviousData, // keep the old list until the new one is there
  });
}

export function useProduct(id) {
  return useQuery({
    queryKey: ["products", id],
    queryFn: () => request("GET", `/api/products/${encodeURIComponent(id)}`),
  });
}

/**
 * Stock for some products, as a map: product id -> how many can be bought (0 to 10).
 * The map is undefined while it is loading, or when inventory-service does not answer.
 * @param {number[]} productIds
 */
export function useStock(productIds) {
  const ids = productIds.join(",");
  const { data } = useQuery({
    queryKey: ["stock", ids],
    queryFn: () => request("GET", `/api/stock?productIds=${ids}`),
    enabled: productIds.length > 0,
  });
  return data && new Map(data.map((stock) => [stock.productId, stock.available]));
}
