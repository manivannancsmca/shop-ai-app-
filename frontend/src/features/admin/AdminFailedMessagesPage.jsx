import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { FAILED_TITLES, FAILED_TONES, findSubject } from "./failedTexts.js";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";

const TABS = [["", "All"], ...Object.entries(FAILED_TITLES)];

/** Messages between the services that one of them could not handle. */
export function AdminFailedMessagesPage() {
  const address = useListAddress();
  const filter = new URLSearchParams({ q: address.text, page: address.page, size: address.size });
  if (address.status) filter.set("status", address.status);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/failed-messages", filter);

  return (
    <>
      <title>Failed messages | Kadai admin</title>
      <h1>Failed messages</h1>
      <p className="quiet">
        A service tried each of these messages 5 times and then gave up. Find and repair the reason first, and then send the
        message again. If it fails again, it comes back to this list.
      </p>
      <ListBox name="Failed messages" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={TABS}
        placeholder="Order, service or problem" list={data} emptyText="There are no failed messages here.">
        <ul className="item-list" aria-busy={isPlaceholderData}>
          {data?.messages.map((message) => (
            <FailedMessage key={message.id} message={message} />
          ))}
        </ul>
      </ListBox>
    </>
  );
}

function FailedMessage({ message }) {
  const subject = findSubject(message);
  return (
    <li>
      <div className="item-head">
        <strong>{message.eventType}</strong>
        <Badge tone={FAILED_TONES[message.status]}>{FAILED_TITLES[message.status]}</Badge>
        <span className="quiet">{formatDateTime(message.failedAt)}</span>
      </div>
      <p>
        {message.service} could not handle it. {subject && <Link to={subject.page}>{subject.text}</Link>}
      </p>
      <p className="problem">{message.problem}</p>
      {message.status === "OPEN" && <Buttons message={message} />}
    </li>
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
      <div className="row-actions">
        <button className="button button-small" disabled={isPending} onClick={() => retry.mutate()}>
          Send again
        </button>
        <button className="button button-white button-small" disabled={isPending} onClick={askAndIgnore}>
          Ignore
        </button>
      </div>
    </>
  );
}
