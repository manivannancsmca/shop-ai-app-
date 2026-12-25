import { Link } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../../shared/formatters.js";
import { useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { SafetyMenu } from "./SafetyMenu.jsx";

/** The results of scripts\run-ai-tests.cmd, the newest first. */
export function TestRunsPage() {
  const { data: runs, error } = useAdminList("/api/admin/ai/test-runs");
  return (
    <>
      <title>Quality tests | Kadai admin</title>
      <SafetyMenu />
      <p className="quiet">
        We ask the assistant the same questions again and check the answers. Start it with scripts\run-ai-tests.cmd after
        every change of a prompt or of the model.
      </p>
      <ErrorMessage error={error} />
      {runs?.length === 0 && <p>Nobody ran the tests yet.</p>}
      {runs?.length > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Started</th>
                <th>Code version</th>
                <th className="number">Passed</th>
                <th className="number">Failed</th>
                <th>Result</th>
              </tr>
            </thead>
            <tbody>
              {runs.map((run) => (
                <tr key={run.id}>
                  <td>
                    <Link to={`/admin/ai-safety/tests/${run.id}`}>{formatDateTime(run.startedAt)}</Link>
                  </td>
                  <td>{run.codeVersion || "-"}</td>
                  <td className="number">{run.passed}</td>
                  <td className="number">{run.failed}</td>
                  <td>
                    <Badge tone={run.failed === 0 ? "success" : "error"}>{run.failed === 0 ? "All passed" : "Look at it"}</Badge>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
