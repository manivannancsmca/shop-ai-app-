import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { FAILED_TITLES, FAILED_TONES, findSubject } from "./failedTexts.js";
import { PageButtons } from "./PageButtons.jsx";

/** Messages between the services that one of them could not handle. */
export function AdminFailedMessagesPage() {
  const [params, setParams] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/failed-messages", params);

  function chooseStatus(event) {
    setParams(event.target.value ? { status: event.target.value } : {});
  }

  return (
    <>
      <title>Failed messages | Kadai admin</title>
      <h1>Failed messages</h1>
      <p className="quiet">
        A service tried each of these messages 5 times and then gave up. Find and repair the reason first, and then send the
        message again. If it fails again, it comes back to this list.
      </p>
      <div className="admin-filters">
        <Field as="select" label="Status" value={params.get("status") ?? ""} onChange={chooseStatus} required={false}>
          <option value="">All</option>
          {Object.entries(FAILED_TITLES).map(([status, title]) => (
            <option key={status} value={status}>
              {title}
            </option>
          ))}
        </Field>
      </div>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>There are no failed messages here.</p>}
      {data?.messages.map((message) => (
        <FailedMessage key={message.id} message={message} />
      ))}
      {data && <PageButtons list={data} />}
    </>
  );
}

function FailedMessage({ message }) {
  const subject = findSubject(message);
  return (
    <article className="card safety-text">
      <p>
        <strong>{message.eventType}</strong> <Badge tone={FAILED_TONES[message.status]}>{FAILED_TITLES[message.status]}</Badge>{" "}
        <span className="quiet">{formatDateTime(message.failedAt)}</span>{" "}
        {subject && <Link to={subject.page}>{subject.text}</Link>}
      </p>
      <p>{message.service} could not handle it.</p>
      <p className="quiet">{message.problem}</p>
      {message.status === "OPEN" && <Buttons message={message} />}
    </article>
  );
}

function Buttons({ message }) {
  const path = `/api/admin/failed-messages/${message.id}`;
  const retry = useAdminChange("POST", `${path}/retry`);
  const ignore = useAdminChange("POST", `${path}/ignore`);
  const isPending = retry.isPending || ignore.isPending;

  function askAndIgnore() {
    if (window.confirm("Ignore this message? Nobody will handle it, and you cannot send it again later.")) {
      ignore.mutate();
    }
  }

  return (
    <>
      <ErrorMessage error={retry.error ?? ignore.error} />
      <p>
        <button className="button" disabled={isPending} onClick={() => retry.mutate()}>
          Send again
        </button>{" "}
        <button className="button button-white" disabled={isPending} onClick={askAndIgnore}>
          Ignore
        </button>
      </p>
    </>
  );
}
