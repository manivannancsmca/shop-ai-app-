import { useAdminChange } from "./adminHooks.js";
import { CLICK_LIMIT, describeMany } from "./failedTexts.js";

/**
 * Ignores all open messages of the search. The props are the same as in RetryAllButton.
 * We also send the number that the admin sees. If a new message came, the server says no.
 */
export function IgnoreAllButton({ text, total, isOld, onDone, onError }) {
  const path = `/api/admin/failed-messages/ignore?${new URLSearchParams({ q: text, expected: total })}`;
  const ignoreAll = useAdminChange("POST", path, (result) => onDone(describeMany("Ignored", result)));
  const count = total > CLICK_LIMIT ? `the oldest ${CLICK_LIMIT}` : `all ${total}`;

  function askAndIgnore() {
    if (window.confirm(`Ignore ${count} messages? Nobody will handle them, and you cannot send them again later.`)) {
      onDone(""); // the old result
      onError(null);
      ignoreAll.mutate(undefined, { onError });
    }
  }

  return (
    <button type="button" className="button button-white" disabled={isOld || ignoreAll.isPending} onClick={askAndIgnore}>
      {ignoreAll.isPending ? "Ignoring…" : `Ignore ${count}`}
    </button>
  );
}
