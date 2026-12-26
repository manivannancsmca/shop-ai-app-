import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { useEffect, useState } from "react";
import { request } from "../../shared/httpClient.js";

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

/**
 * Product names for the search box. If this does not work, there are only no suggestions.
 * @param {string} typed what the customer has typed until now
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

/** The value, but only after it did not change for 200 milliseconds. So we do not ask the server for every letter. */
function useDelayed(value) {
  const [delayed, setDelayed] = useState(value);
  useEffect(() => {
    const timer = setTimeout(() => setDelayed(value), 200);
    return () => clearTimeout(timer);
  }, [value]);
  return delayed;
}

export function useProduct(id) {
  return useQuery({
    queryKey: ["products", id],
    queryFn: () => request("GET", `/api/products/${encodeURIComponent(id)}`),
  });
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

/**
 * The photos that some products have now, as a map: product id -> photo id. An order does not save the photo,
 * because the old one is deleted when an admin changes it. Without an answer, the pages show drawings.
 * @param {number[]} productIds
 */
export function usePhotoIds(productIds) {
  const ids = [...new Set(productIds)].join(","); // the same product can be in several orders
  const { data } = useQuery({
    queryKey: ["products", "photos", ids],
    queryFn: () => request("GET", `/api/product-photos?productIds=${ids}`),
    enabled: productIds.length > 0,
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
