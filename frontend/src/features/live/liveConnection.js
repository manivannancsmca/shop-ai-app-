const SILENCE = 50_000; // the server sends a sign every 20 seconds, so after this time the connection is dead
const SHORT = 10_000; // a connection that ends sooner did not really work
const LONGEST_WAIT = 30_000;

/**
 * Keeps one connection for the whole browser, and connects again when it breaks.
 *
 * Why only one? A browser opens at most 6 connections to one address. With one for each tab, a customer with many open
 * products could load nothing more. So the tab that the customer looked at last takes the connection over ("steal").
 * "focus" is for two windows next to each other: both are visible, and the one with the last click gets it.
 * @param {(onEvent: (name: string, data: object) => void, signal: AbortSignal) => Promise<void>} watch opens the connection
 * @param {(name: string, data: object) => void} onEvent
 * @returns {() => void} stops everything
 */
export function connectThisTab(watch, onEvent) {
  let connection = null; // null: another tab has it, or there is none

  async function takeOver() {
    if (connection || document.hidden) return;
    const own = new AbortController();
    connection = own;
    // The promise fails when another tab takes over. That is normal
    await navigator.locks.request("live-messages", { steal: true }, () => stayConnected(watch, onEvent, own.signal))
      .catch(() => {});
    own.abort();
    if (connection === own) connection = null;
  }

  takeOver();
  document.addEventListener("visibilitychange", takeOver);
  window.addEventListener("focus", takeOver);
  return () => {
    document.removeEventListener("visibilitychange", takeOver);
    window.removeEventListener("focus", takeOver);
    connection?.abort();
  };
}

/** Ends only when the signal says so, or when the login is over. */
export async function stayConnected(watch, onEvent, signal) {
  let failures = 0;
  while (!signal.aborted) {
    const start = Date.now();
    try {
      await watchUntilSilence(watch, onEvent, signal);
    } catch (error) {
      if (error.status === 401) return; // the customer must sign in again
    }
    if (signal.aborted) return;
    failures = Date.now() - start > SHORT ? 0 : failures + 1;
    await wait(findWait(failures), signal);
    // Nobody looks at this tab: do not ask for a new login token all the time
    await waitUntilVisible(signal);
  }
}

/**
 * About 1, 2, 4, 8, 16 and then always 30 seconds. The random part is important when the shop starts again:
 * without it, all customers would come back in the same moment.
 */
export function findWait(failures, random = Math.random()) {
  return Math.min(1000 * 2 ** Math.max(failures - 1, 0), LONGEST_WAIT) * (0.5 + random / 2);
}

/** After sleep mode, a connection can look open but is dead. We notice it because the signs of the server are missing. */
async function watchUntilSilence(watch, onEvent, signal) {
  const silence = new AbortController();
  let timer = setTimeout(() => silence.abort(), SILENCE);
  try {
    await watch((name, data) => {
      clearTimeout(timer);
      timer = setTimeout(() => silence.abort(), SILENCE);
      onEvent(name, data);
    }, AbortSignal.any([signal, silence.signal]));
  } finally {
    clearTimeout(timer);
  }
}

function wait(milliseconds, signal) {
  return new Promise((resolve) => {
    const timer = setTimeout(resolve, milliseconds);
    signal.addEventListener("abort", () => {
      clearTimeout(timer);
      resolve();
    }, { once: true });
  });
}

function waitUntilVisible(signal) {
  if (!document.hidden || signal.aborted) return undefined;
  return new Promise((resolve) => {
    document.addEventListener("visibilitychange", resolve, { once: true, signal });
    signal.addEventListener("abort", resolve, { once: true });
  });
}
