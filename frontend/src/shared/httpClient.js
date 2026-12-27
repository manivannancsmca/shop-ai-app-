import { readEvents } from "./eventStream.js";

/** An error answer from the server. "code" is for our code, "message" is for people. */
export class ApiError extends Error {
  constructor(status, code, message, fieldErrors = {}) {
    super(message);
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors; // for example { email: "must not be blank" }
  }
}

// The access token is only in memory. In localStorage, a bad script could steal it more easily.
let accessToken = null;
let refreshing = null;
let onSessionEnd = () => {};
let clockDifference = 0; // milliseconds that the clock of the server is ahead of the clock of this computer

export function setAccessToken(token) {
  accessToken = token;
}

/** The time on the server. The clock of the customer can be wrong, so use this to count down to a time of the server. */
export function serverNow() {
  return Date.now() + clockDifference;
}

/** "CUSTOMER" or "ADMIN", or null for a guest. We only read it here. The server checks the token. */
export function readRole() {
  if (!accessToken) {
    return null;
  }
  // The middle part of the token is JSON
  const middle = accessToken.split(".")[1].replaceAll("-", "+").replaceAll("_", "/");
  return JSON.parse(atob(middle)).roles[0];
}

/** The function is called when the login has expired. */
export function setOnSessionEnd(listener) {
  onSessionEnd = listener;
}

/**
 * Calls our API and returns the JSON answer.
 * If the access token is too old (401), it gets a new one and tries once more.
 * @param {string} method for example "GET"
 * @param {string} path for example "/api/cart"
 * @param {object} [body] is sent as JSON. FormData is sent as it is, for files
 * @param {object} [headers] extra headers
 */
export async function request(method, path, body, headers = {}) {
  return readAnswer(await sendWithLogin(method, path, body, headers));
}

/**
 * Like request("POST", ...), but the server sends its answer in several parts (Server-Sent Events).
 * @param {(name: string, data: object) => void} onEvent is called for each part
 * @param {AbortSignal} signal closes the connection. Then this function throws an error
 */
export async function requestEvents(path, body, onEvent, signal) {
  const response = await sendWithLogin("POST", path, body, { Accept: "text/event-stream, application/json" }, signal);
  if (response.ok && response.headers.get("Content-Type")?.startsWith("text/event-stream")) {
    await readEvents(response, onEvent);
  } else {
    // An error before the first part is a normal JSON answer
    onEvent("answer", await readAnswer(response));
  }
}

/**
 * Opens a connection that stays open, and the server sends an event when something is new.
 * @param {(name: string, data: object) => void} onEvent
 * @param {AbortSignal} signal closes the connection. Then this function throws an error
 */
export async function watchEvents(path, onEvent, signal) {
  const response = await sendWithLogin("GET", path, undefined, { Accept: "text/event-stream, application/json" }, signal);
  if (!response.ok) {
    await readAnswer(response); // throws an ApiError
  }
  await readEvents(response, onEvent);
}

async function sendWithLogin(method, path, body, headers, signal) {
  const tokenWeUsed = accessToken;
  let response = await send(method, path, body, headers, true, signal);

  if (response.status === 401 && tokenWeUsed) {
    // Maybe another call already got a new token while we were waiting
    const hasNewToken = accessToken !== tokenWeUsed || (await refreshAccessToken());
    if (hasNewToken) {
      response = await send(method, path, body, headers, true, signal);
    }
  }
  return response;
}

/**
 * Gets a new access token with the refresh cookie. Returns true if it worked.
 * A refresh cookie works only once. So all calls of this page share one refresh (the variable
 * "refreshing"), and two browser tabs wait for each other (navigator.locks).
 */
export function refreshAccessToken() {
  if (!refreshing) {
    refreshing = navigator.locks.request("refresh-token", callRefresh).finally(() => {
      refreshing = null;
    });
  }
  return refreshing;
}

async function callRefresh() {
  const response = await send("POST", "/api/auth/refresh", undefined, {}, false);
  if (response.ok) {
    accessToken = (await response.json()).accessToken;
    return true;
  }
  if (response.status === 401) {
    accessToken = null;
    onSessionEnd();
  }
  return false;
}

async function send(method, path, body, headers, withToken = true, signal) {
  const allHeaders = { ...headers };
  const isFile = body instanceof FormData; // the browser sets the content type for it
  if (body !== undefined && !isFile) {
    allHeaders["Content-Type"] = "application/json";
  }
  if (withToken && accessToken) {
    allHeaders.Authorization = `Bearer ${accessToken}`;
  }
  try {
    const response = await fetch(path, { method, headers: allHeaders, body: isFile ? body : body && JSON.stringify(body), signal });
    const serverTime = Date.parse(response.headers?.get("Date"));
    if (serverTime) {
      clockDifference = serverTime - Date.now();
    }
    return response;
  } catch {
    throw new ApiError(0, "NO_CONNECTION", "We cannot reach the shop. Please check your connection.");
  }
}

async function readAnswer(response) {
  const text = await response.text();
  let answer = null;
  try {
    answer = text ? JSON.parse(text) : null;
  } catch {
    // Not JSON, for example an error page. We use our own message below.
  }
  if (response.ok) {
    return answer;
  }
  throw new ApiError(response.status, answer?.code, answer?.detail ?? messageFor(response.status), answer?.errors);
}

function messageFor(status) {
  if (status === 401) return "Please sign in again.";
  if (status === 403) return "You are not allowed to do this.";
  if (status === 429) return "Too many tries. Please wait a minute.";
  return "The shop has a problem now. Please try again.";
}
