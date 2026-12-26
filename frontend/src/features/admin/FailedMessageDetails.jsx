import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminChange } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { FAILED_TITLES, FAILED_TONES, findSubject } from "./failedTexts.js";
import { PanelHead } from "./SidePanel.jsx";

/** One failed message in the side panel. The admin reads the problem, and then sends it again or ignores it. */
export function FailedMessageDetails({ message, close, onDone }) {
  const subject = findSubject(message);
  const path = `/api/admin/failed-messages/${message.id}`;
  const retry = useAdminChange("POST", `${path}/retry`, () => onDone("Sent again"));
  const ignore = useAdminChange("POST", `${path}/ignore`, () => onDone("Ignored"));
  const isPending = retry.isPending || ignore.isPending;
  const isOpen = message.status === "OPEN";

  function askAndIgnore() {
    if (window.confirm("Ignore this message? Nobody will handle it, and you cannot send it again later.")) {
      retry.reset(); // the error of the other button is old now
      ignore.mutate(undefined, { onSuccess: close });
    }
  }

  function sendAgain() {
    ignore.reset();
    retry.mutate(undefined, { onSuccess: close });
  }

  return (
    <>
      <PanelHead title={message.eventType} close={close}>
        <p className="quiet">
          <Badge tone={FAILED_TONES[message.status]}>{FAILED_TITLES[message.status]}</Badge>
          {formatDateTime(message.failedAt)}
          {subject && <Link to={subject.page}>{subject.text}</Link>}
        </p>
      </PanelHead>
      <div className="panel-body">
        <section className="panel-box text-box">
          <h3>{message.service} could not handle it</h3>
          <p className="problem">{message.problem}</p>
        </section>
        <p className="quiet ai-note">
          {isOpen
            ? "The service tried this message 5 times and then gave up. Find and repair the reason first, and then " +
              "send the message again. If it fails again, it comes back to the list."
            : "Somebody already took care of this message."}
        </p>
      </div>
      <footer className="panel-foot">
        <ErrorMessage error={retry.error ?? ignore.error} />
        <button type="button" className="button button-white" onClick={close}>
          Close
        </button>
        {isOpen && (
          <>
            <button type="button" className="button button-white" disabled={isPending} onClick={askAndIgnore}>
              Ignore
            </button>
            <button type="button" className="button" disabled={isPending} onClick={sendAgain}>
              Send again
            </button>
          </>
        )}
      </footer>
    </>
  );
}
