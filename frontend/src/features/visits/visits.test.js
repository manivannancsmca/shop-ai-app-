import { expect, test } from "vitest";
import { findSource } from "./visits.js";

const SHOP = "https://kadai.example/";

test.each([
  ["", "DIRECT"],
  ["https://kadai.example/cart", "DIRECT"],
  ["https://www.google.co.in/", "SEARCH"],
  ["https://duckduckgo.com/", "SEARCH"],
  ["https://l.facebook.com/", "SOCIAL"],
  ["https://t.co/abc", "SOCIAL"],
  ["https://mail.google.com/", "EMAIL"],
  ["https://a-food-blog.example/best-shops", "OTHER"],
])("the page before %s is %s", (referrer, source) => {
  expect(findSource(SHOP, referrer)).toBe(source);
});

test.each([
  ["?utm_medium=email", "EMAIL"],
  ["?utm_medium=Social", "SOCIAL"],
  ["?utm_medium=cpc", "ADS"],
  ["?gclid=123", "ADS"],
])("a link with %s is %s, also when it comes from Google", (search, source) => {
  expect(findSource(SHOP + search, "https://www.google.com/")).toBe(source);
});
