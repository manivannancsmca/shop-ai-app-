import { Link } from "react-router";
import { formatDateTime } from "../../../shared/formatters.js";
import { useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { ListBox } from "../ListBox.jsx";
import { share } from "../dashboard/reportMath.js";
import { useListAddress } from "../listHooks.js";
import { SafetyPage } from "./SafetyPage.jsx";
import { describeResult } from "./safetyTexts.js";

/** The results of scripts\run-ai-tests.cmd, the newest first. */
export function TestRunsPage() {
  const address = useListAddress();
  const { data: runs, error } = useAdminList("/api/admin/ai/test-runs");
  return (
    <SafetyPage title="Quality tests" side={
      <>
        {runs?.length > 0 && <NewestRun run={runs[0]} />}
        <p className="quiet ai-note">
          We ask the assistant the same questions again and check the answers. Start it with scripts\run-ai-tests.cmd after
          every change of a prompt or of the model. With the word "all" behind it, it asks more questions. You get an email
          if an area does not reach its target. The judge is a second AI model that reads the answers. It only gives you a
          hint.
        </p>
      </>
    }>
      <ListBox name="Test runs" total={runs?.length} error={error} address={address} emptyText="Nobody ran the tests yet.">
        <div className="table-box row-list run-list" tabIndex={0} role="group" aria-label="Test runs">
          <table>
            <thead>
              <tr>
                <th>Started</th>
                <th>Code version</th>
                <th className="number">Passed</th>
                <th className="number">Failed</th>
                <th className="number">Judge: bad</th>
                <th>Result</th>
              </tr>
            </thead>
            <tbody>
              {runs?.map((run) => (
                <tr key={run.id}>
                  <td>
                    <Link to={`/admin/ai-safety/tests/${run.id}`}>{formatDateTime(run.startedAt)}</Link>
                  </td>
                  <td>{run.codeVersion || "-"}</td>
                  <td className="number">{run.passed}</td>
                  <td className="number">{run.failed}</td>
                  <td className="number">{run.judgedBad ?? "-"}</td>
                  <td>
                    <Badge tone={describeResult(run).tone}>{describeResult(run).text}</Badge>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ListBox>
    </SafetyPage>
  );
}

function NewestRun({ run }) {
  return (
    <section className="card">
      <h2>Newest run</h2>
      <p className="big-number">
        <strong>{share(run.passed, run.passed + run.failed)}%</strong> passed
      </p>
      <Badge tone={describeResult(run).tone}>{describeResult(run).text}</Badge>
      <p className="quiet">{formatDateTime(run.startedAt)}</p>
    </section>
  );
}
