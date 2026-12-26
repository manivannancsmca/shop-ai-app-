import { useState } from "react";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";
import { AlertDetails } from "./AlertDetails.jsx";
import { AlertStatus } from "./AlertStatus.jsx";
import { BackupNote } from "./BackupNote.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { TableHead } from "./TableHead.jsx";
import { SidePanel } from "./SidePanel.jsx";
import { useWaitingTabs } from "./waitingTabs.js";

const TABS = [["", "All"], ["true", "Still there"]];

const COLUMNS = [
  { title: "Problem", sort: "kind", kind: "group" },
  { title: "What happened" },
  { title: "Started", sort: "startedAt", kind: "date" },
  { title: "Status" },
];

/**
 * Problems that the shop found by itself. Every admin also got an email about them.
 * On a big screen the page is as high as the window, and only the rows of the table scroll.
 */
export function AdminAlertsPage() {
  const address = useListAddress();
  const { params, text, page, size } = address;
  const onlyOpen = params.get("open") === "true";
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/alerts",
    new URLSearchParams({ q: text, open: onlyOpen, page, size, ...address.options }));
  const tabs = useWaitingTabs(TABS, (tab) => `/admin/alerts?open=${tab}`);
  const [chosen, setChosen] = useState(null);

  return (
    <div className="list-page">
      <title>Alerts | Kadai admin</title>
      <div className="ai-head">
        <div>
          <h1>Alerts</h1>
          <p className="quiet ai-note">The shop looks for problems every minute, and sends you an email about them.</p>
          <BackupNote />
        </div>
      </div>
      <ListBox name="Alerts" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={tabs}
        tabName="open" list={data}
        days="Started" columns={COLUMNS}
        placeholder="Words from the problem" emptyText={onlyOpen ? "There is no problem now." : "There was no problem until now."}>
        <AlertRows address={address} alerts={data?.alerts} isOld={isPlaceholderData} onChoose={setChosen} />
      </ListBox>
      {chosen && (
        <SidePanel label="Alert" onClosed={() => setChosen(null)}>
          {(close) => (
            // The problem can end while the panel is open, so we take the newest one from the list
            <AlertDetails alert={data?.alerts.find((alert) => alert.id === chosen.id) ?? chosen} close={close} />
          )}
        </SidePanel>
      )}
    </div>
  );
}

function AlertRows({ address, alerts, isOld, onChoose }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list alert-list" tabIndex={0} role="group" aria-label="Alerts" aria-busy={isOld}>
      <table>
        <TableHead columns={COLUMNS} address={address} />
        <tbody>
          {alerts.map((alert) => (
            // The button covers the row, so only a title on the row can show a text that is cut
            <tr key={alert.id} title={`${alert.title}\n${alert.text}`}>
              <td>
                <button className="link-button" onClick={() => onChoose(alert)}>
                  {alert.title}
                </button>
              </td>
              <td>{alert.text}</td>
              <td>{formatDateTime(alert.startedAt)}</td>
              <td>
                <AlertStatus alert={alert} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
