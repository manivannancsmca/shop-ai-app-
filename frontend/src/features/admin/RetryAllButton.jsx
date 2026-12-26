import { useAdminChange } from "./adminHooks.js";
import { CLICK_LIMIT, describeMany } from "./failedTexts.js";

/**
 * Sends all open messages of the search again. One click sends not more than 100, the oldest first.
 * @param {{text: string, total: number, isOld: boolean, onDone: (result: string) => void, onError: (error: Error | null) => void}} props
 *   text: the search. total: how many open messages it finds. isOld: the list of the new search is not here yet
 */
export function RetryAllButton({ text, total, isOld, onDone, onError }) {
  const path = `/api/admin/failed-messages/retry?${new URLSearchParams({ q: text })}`;
  const retryAll = useAdminChange("POST", path, (result) => onDone(describeMany("Sent again", result)));
  const count = total > CLICK_LIMIT ? `the oldest ${CLICK_LIMIT}` : `all ${total}`;

  function askAndSend() {
    if (window.confirm(`Send ${count} messages again? Do this only after the reason is repaired. Otherwise they fail again.`)) {
      onDone(""); // the old result
      onError(null);
      retryAll.mutate(undefined, { onError });
    }
  }

  return (
    <button type="button" className="button" disabled={isOld || retryAll.isPending} onClick={askAndSend}>
      {retryAll.isPending ? "Sending…" : `Send ${count} again`}
    </button>
  );
}
