import { beforeEach, expect, test, vi } from "vitest";
import { refreshAccessToken, request, setAccessToken, setOnSessionEnd } from "./httpClient.js";

const json = (status, body) => new Response(JSON.stringify(body), { status });

beforeEach(() => setAccessToken("old"));

test("three calls with an old token share one refresh", async () => {
  let refreshCalls = 0;
  vi.stubGlobal("fetch", async (path, { headers }) => {
    if (path === "/api/auth/refresh") {
      refreshCalls++;
      return json(200, { accessToken: "new" });
    }
    return headers.Authorization === "Bearer new" ? json(200, { path }) : json(401, {});
  });

  const answers = await Promise.all([request("GET", "/a"), request("GET", "/b"), request("GET", "/c")]);

  expect(answers).toEqual([{ path: "/a" }, { path: "/b" }, { path: "/c" }]);
  expect(refreshCalls).toBe(1);
});

test("when the refresh is refused, the login ends", async () => {
  const listener = vi.fn();
  setOnSessionEnd(listener);
  vi.stubGlobal("fetch", async () => json(401, { code: "LOGIN_FAILED" }));

  expect(await refreshAccessToken()).toBe(false);
  expect(listener).toHaveBeenCalledOnce();
});

test("an error answer becomes an ApiError with code and message", async () => {
  vi.stubGlobal("fetch", async () => json(409, { code: "CART_FULL", detail: "The cart is full." }));

  await expect(request("PUT", "/api/cart/items/1", { quantity: 1 }))
    .rejects.toMatchObject({ status: 409, code: "CART_FULL", message: "The cart is full." });
});
