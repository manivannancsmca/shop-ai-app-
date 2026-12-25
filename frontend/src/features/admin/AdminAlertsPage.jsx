import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { PageButtons } from "./PageButtons.jsx";

/** Problems that the shop found by itself. Every admin also got an email about them. */
export function AdminAlertsPage() {
  const [params] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/alerts", params);

  return (
    <>
      <title>Alerts | Kadai admin</title>
      <h1>Alerts</h1>
      <p className="quiet">
        The shop looks for problems every minute. You get an email when a problem starts, and one more each day until it is
        gone.
      </p>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>There was no problem until now.</p>}
      {data?.alerts.length > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Problem</th>
                <th>Started</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {data.alerts.map((alert) => (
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
      )}
      {data && <PageButtons list={data} />}
    </>
  );
}
