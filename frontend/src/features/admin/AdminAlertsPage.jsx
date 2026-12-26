import { Link } from "react-router";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";

const TABS = [["", "All"], ["true", "Still there"]];

/** Problems that the shop found by itself. Every admin also got an email about them. */
export function AdminAlertsPage() {
  const address = useListAddress();
  const onlyOpen = address.params.get("open") === "true";
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/alerts",
    new URLSearchParams({ q: address.text, open: onlyOpen, page: address.page, size: address.size }));

  return (
    <>
      <title>Alerts | Kadai admin</title>
      <h1>Alerts</h1>
      <p className="quiet">
        The shop looks for problems every minute. You get an email when a problem starts, and one more each day until it is
        gone.
      </p>
      <ListBox name="Alerts" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={TABS}
        placeholder="Words from the problem" tabName="open" list={data} emptyText={onlyOpen ? "There is no problem now." : "There was no problem until now."}>
        <div className="table-box row-list alert-list" aria-busy={isPlaceholderData}>
          <table>
            <thead>
              <tr>
                <th>Problem</th>
                <th>Started</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {data?.alerts.map((alert) => (
                <tr key={alert.id}>
                  <td>
                    <Link to={alert.page}>{alert.title}</Link>
                    <p className="quiet">{alert.text}</p>
                  </td>
                  <td>{formatDateTime(alert.startedAt)}</td>
                  <td>
                    <Badge tone={alert.endedAt ? "success" : "error"}>{alert.endedAt ? "Solved" : "Still there"}</Badge>
                    {alert.endedAt && <p className="quiet">{formatDateTime(alert.endedAt)}</p>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ListBox>
    </>
  );
}
