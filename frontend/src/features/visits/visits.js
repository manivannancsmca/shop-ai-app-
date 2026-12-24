import { request } from "../../shared/httpClient.js";

const SEARCH = ["google", "bing", "duckduckgo", "yahoo", "ecosia"];
const SOCIAL = ["facebook", "instagram", "youtube", "whatsapp", "linkedin", "pinterest", "reddit", "x", "t"]; // t.co is X

/**
 * Where does the visitor come from?
 * A link in our own email or advert can say it: https://our-shop/?utm_medium=email
 * Otherwise we look at the page before (the referrer).
 * @param {string} address the full address of this page
 * @param {string} referrer the full address of the page before, or ""
 * @returns {"DIRECT" | "SEARCH" | "SOCIAL" | "EMAIL" | "ADS" | "OTHER"}
 */
export function findSource(address, referrer) {
  const page = new URL(address);
  const medium = page.searchParams.get("utm_medium")?.toLowerCase();
  if (medium === "email") return "EMAIL";
  if (medium === "social") return "SOCIAL";
  if (["ads", "cpc", "paid"].includes(medium) || page.searchParams.has("gclid")) return "ADS"; // gclid: a Google advert

  if (!referrer) return "DIRECT";
  const host = new URL(referrer).hostname;
  if (host === page.hostname) return "DIRECT";
  if (host.startsWith("mail.") || host.startsWith("outlook.")) return "EMAIL";
  const names = host.split("."); // "www.google.co.in" -> www, google, co, in
  if (names.some((name) => SEARCH.includes(name))) return "SEARCH";
  if (names.some((name) => SOCIAL.includes(name))) return "SOCIAL";
  return "OTHER";
}

/**
 * Tells the server "a visitor did this step". The admin sees the numbers in the dashboard.
 * Each browser tab counts a step only once. We send nothing about the person.
 * @param {"VISIT" | "PRODUCT_VIEW" | "ADD_TO_CART"} step
 */
export function countStep(step) {
  const key = `kadai-step-${step}`;
  if (sessionStorage.getItem(key)) {
    return;
  }
  sessionStorage.setItem(key, "yes");
  // Remember the source, because later pages of the shop do not know it any more
  const source = sessionStorage.getItem("kadai-source") ?? findSource(window.location.href, document.referrer);
  sessionStorage.setItem("kadai-source", source);
  // Counting is not important for the customer, so we ignore an error
  request("POST", "/api/visits", { step, source }).catch(() => {});
}
