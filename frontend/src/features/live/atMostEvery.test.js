import { afterEach, beforeEach, expect, test, vi } from "vitest";
import { atMostEvery } from "./atMostEvery.js";

beforeEach(() => vi.useFakeTimers());
afterEach(() => vi.useRealTimers());

test("loads at once, and many calls together are only one more", () => {
  const load = vi.fn();
  const loadSoon = atMostEvery(5000, load);

  loadSoon();
  expect(load).toHaveBeenCalledTimes(1);

  for (let i = 0; i < 100; i++) loadSoon();
  vi.advanceTimersByTime(4999);
  expect(load).toHaveBeenCalledTimes(1);
  vi.advanceTimersByTime(1);
  expect(load).toHaveBeenCalledTimes(2);

  vi.advanceTimersByTime(60_000); // nothing new, so nothing to load
  expect(load).toHaveBeenCalledTimes(2);
  loadSoon();
  expect(load).toHaveBeenCalledTimes(3);
});

test("orders that never stop are loaded once in each pause", () => {
  const load = vi.fn();
  const loadSoon = atMostEvery(5000, load);

  for (let second = 0; second < 60; second++) {
    loadSoon();
    vi.advanceTimersByTime(1000);
  }

  expect(load).toHaveBeenCalledTimes(13); // the first one, and one after each 5 seconds
});
