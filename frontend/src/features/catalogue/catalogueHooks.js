import { keepPreviousData, useQueries, useQuery } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";
import { useDelayed } from "../../shared/useDelayed.js";
import { addNewCategories } from "./categories.js";

/**
 * @param {URLSearchParams} params for example q=milk&sort=PRICE_LOW_TO_HIGH
 */
export function useProductSearch(params) {
  const text = params.toString();
  return useQuery({
    queryKey: ["products", "search", text],
    queryFn: () => request("GET", `/api/search/products?${text}`),
    placeholderData: keepPreviousData, // keep the old list until the new one is there
  });
}

/** The names of all categories. If the server does not answer, only the new ones from an admin are missing. */
export function useCategoryNames() {
  const { data } = useQuery({
    queryKey: ["products", "categories"],
    queryFn: () => request("GET", "/api/categories"),
    staleTime: 5 * 60_000, // a new category is rare
    retry: false,
  });
  return addNewCategories(data ?? []);
}

/** The brands of all results, without looking at the other filters. An empty list until we know them. */
export function useBrands(q, category) {
  const params = new URLSearchParams();
  if (q) params.set("q", q);
  if (category) params.set("category", category);
  const { data } = useQuery({
    queryKey: ["products", "brands", q, category],
    queryFn: () => request("GET", `/api/search/brands?${params}`),
  });
  return data ?? [];
}

/**
 * Product names, categories and brands for the search box. If this does not work, there are only no suggestions.
 * @param {string} typed what the customer has typed until now
 * @returns {{type: "PRODUCT" | "CATEGORY" | "BRAND", text: string, corrected: boolean}[]} corrected: for a typing mistake
 */
export function useSuggestions(typed) {
  const text = useDelayed(typed.trim());
  const { data } = useQuery({
    queryKey: ["products", "suggestions", text],
    queryFn: () => request("GET", `/api/search/suggestions?q=${encodeURIComponent(text)}`),
    enabled: text.length >= 2,
    placeholderData: keepPreviousData,
    staleTime: 60_000,
    retry: false,
  });
  return text.length >= 2 ? (data ?? []) : [];
}

export function useProduct(id) {
  return useQuery(productQuery(id));
}

/**
 * A few products, each with its own call. A product that is no longer sold is left out.
 * @param {number[]} ids
 */
export function useProducts(ids) {
  // For one minute, use the products that we already have. Else each visit of the start page makes all calls again
  const answers = useQueries({ queries: ids.map((id) => ({ ...productQuery(id), staleTime: 60_000 })) });
  return {
    products: answers.filter((answer) => answer.data).map((answer) => answer.data),
    isLoading: answers.some((answer) => answer.isPending),
  };
}

function productQuery(id) {
  return {
    queryKey: ["products", String(id)], // the id in the address of a page is a text
    queryFn: () => request("GET", `/api/products/${encodeURIComponent(id)}`),
  };
}

/** The photos of a product after its main photo. Without an answer, the page shows only the main photo. */
export function useExtraPhotoIds(productId) {
  return useQuery({
    queryKey: ["products", "extra-photos", productId],
    queryFn: () => request("GET", `/api/product-photos/extra?productId=${productId}`),
  });
}

/** Products that our team chose, for "Goes well with". */
export function useMatches(productId) {
  return useQuery({
    queryKey: ["products", "matches", productId],
    queryFn: () => request("GET", `/api/product-matches?productId=${productId}`),
  });
}

/** The ids for the address, each one only once. The orders in the chat have no product ids, so we leave them out. */
export function writeIds(productIds) {
  return [...new Set(productIds.filter(Boolean))].join(",");
}

/**
 * The photos that some products have now, as a map: product id -> photo id. An order does not save the photo,
 * because the old one is deleted when an admin changes it. Without an answer, the pages show drawings.
 * @param {number[]} productIds
 */
export function usePhotoIds(productIds) {
  const ids = writeIds(productIds); // the same product can be in several orders
  const { data } = useQuery({
    queryKey: ["products", "photos", ids],
    queryFn: () => request("GET", `/api/product-photos?productIds=${ids}`),
    enabled: ids !== "",
  });
  return new Map(data?.map((photo) => [photo.productId, photo.photoId]));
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
