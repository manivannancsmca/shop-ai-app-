import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { findWait, stayConnected } from "./liveConnection.js";

beforeEach(() => {
  vi.useFakeTimers();
  vi.stubGlobal("document", { hidden: false });
});

afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
});

/** A connection that stays open until somebody closes it. */
const untilClosed = (signal) =>
  new Promise((resolve, reject) => signal.addEventListener("abort", () => reject(new Error("closed"))));

test("waits longer after each failure, but at most 30 seconds", () => {
  expect([1, 2, 3, 4, 5, 6, 20].map((failures) => findWait(failures, 1))).toEqual([1000, 2000, 4000, 8000, 16000, 30000, 30000]);
  expect(findWait(3, 0)).toBe(2000); // not all customers wait the same time
});

test("connects again after an error, and passes the events on", async () => {
  const page = new AbortController();
  const events = [];
  let tries = 0;
  const watch = async (onEvent, signal) => {
    tries++;
    if (tries < 3) throw new Error("no connection");
    onEvent("message", { title: "Packed" });
    await untilClosed(signal);
  };

  const end = stayConnected(watch, (name, data) => events.push([name, data.title]), page.signal);
  await vi.advanceTimersByTimeAsync(5000);
  expect(tries).toBe(3);
  expect(events).toEqual([["message", "Packed"]]);

  page.abort();
  await end;
  expect(tries).toBe(3);
});

test("a connection without a sign of the server is opened again", async () => {
  const page = new AbortController();
  let tries = 0;
  const watch = async (onEvent, signal) => {
    tries++;
    if (tries === 1) setTimeout(() => onEvent("still-here", {}), 20_000);
    await untilClosed(signal);
  };

  const end = stayConnected(watch, () => {}, page.signal);
  await vi.advanceTimersByTimeAsync(69_000);
  expect(tries).toBe(1); // 50 seconds after the last sign, not after the start
  await vi.advanceTimersByTimeAsync(3000);
  expect(tries).toBe(2);

  page.abort();
  await end;
});

test("stops when the login is over", async () => {
  const watch = vi.fn(async () => {
    throw Object.assign(new Error("Please sign in again."), { status: 401 });
  });

  await stayConnected(watch, () => {}, new AbortController().signal);

  expect(watch).toHaveBeenCalledOnce();
});
