import { useState } from "react";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { FailedMessageDetails } from "./FailedMessageDetails.jsx";
import { FAILED_TITLES, FAILED_TONES, findSubject } from "./failedTexts.js";
import { IgnoreAllButton } from "./IgnoreAllButton.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { RetryAllButton } from "./RetryAllButton.jsx";
import { SidePanel } from "./SidePanel.jsx";
import { useWaitingTabs } from "./waitingTabs.jsx";

const TABS = [["", "All"], ...Object.entries(FAILED_TITLES)];

/**
 * Messages between the services that one of them could not handle.
 * On a big screen the page is as high as the window, and only the rows of the table scroll.
 */
export function AdminFailedMessagesPage() {
  const address = useListAddress();
  const { params, text, status, page, size, change } = address;
  const filter = new URLSearchParams({ q: text, page, size });
  if (status) filter.set("status", status);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/failed-messages", filter);
  const tabs = useWaitingTabs(TABS, (tab) => `/admin/failed-messages?status=${tab}`);
  const [chosen, setChosen] = useState(null);
  const [done, setDone] = useState("");
  const [allError, setAllError] = useState(null); // of the buttons for all messages

  function choose(message) {
    setDone("");
    setAllError(null);
    setChosen(message);
  }

  return (
    <div className="list-page">
      <title>Failed messages | Kadai admin</title>
      <div className="ai-head">
        <div>
          <h1>Failed messages</h1>
          {!done && <p className="quiet ai-note">Click a message to read the problem, and to send it again.</p>}
          <p className="ai-note saved-note" role="status">{done}</p>
        </div>
        <ListSearch name="Failed messages" placeholder="Order, service or problem" text={text}
          onSearch={(q) => change({ q }, { replace: true })} />
        {/* Only in this tab: here the total is the number of the open messages */}
        {status === "OPEN" && data?.total > 0 && (
          <div className="all-buttons">
            <IgnoreAllButton text={text} total={data.total} isOld={isPlaceholderData} onDone={setDone} onError={setAllError} />
            <RetryAllButton text={text} total={data.total} isOld={isPlaceholderData} onDone={setDone} onError={setAllError} />
          </div>
        )}
      </div>
      <ListBox name="Failed messages" total={data?.total} isOld={isPlaceholderData} error={allError ?? error} address={address}
        tabs={tabs} list={data} emptyText="There are no failed messages here.">
        <MessageRows key={params.toString()} messages={data?.messages} isOld={isPlaceholderData} onChoose={choose} />
      </ListBox>
      {chosen && (
        <SidePanel label="Failed message" onClosed={() => setChosen(null)}>
          {(close) => (
            // Another admin can be faster, so we take the newest status from the list
            <FailedMessageDetails message={data?.messages.find((message) => message.id === chosen.id) ?? chosen}
              close={close} onDone={(result) => setDone(`${result}: ${chosen.eventType} for ${chosen.service}.`)} />
          )}
        </SidePanel>
      )}
    </div>
  );
}

function MessageRows({ messages, isOld, onChoose }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list failed-list" tabIndex={0} role="group" aria-label="Failed messages"
      aria-busy={isOld}>
      <table>
        <thead>
          <tr>
            <th>Message</th>
            <th>About</th>
            <th>Service</th>
            <th>Problem</th>
            <th>Failed</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {messages.map((message) => (
            // The button covers the row, so only a title on the row can show a text that is cut
            <tr key={message.id} title={message.problem}>
              <td>
                <button className="link-button" onClick={() => onChoose(message)}>
                  {message.eventType}
                </button>
              </td>
              <td>{findSubject(message)?.text}</td>
              <td>{message.service}</td>
              <td>{message.problem}</td>
              <td>{formatDateTime(message.failedAt)}</td>
              <td>
                <Badge tone={FAILED_TONES[message.status]}>{FAILED_TITLES[message.status]}</Badge>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
