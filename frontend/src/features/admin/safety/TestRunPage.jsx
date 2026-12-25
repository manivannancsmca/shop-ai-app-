import { useParams } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../../shared/formatters.js";
import { useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { SafetyMenu } from "./SafetyMenu.jsx";
import { AREA_TITLES, countAreas, describeResult } from "./safetyTexts.js";

/** One test run with all questions and answers. */
export function TestRunPage() {
  const { id } = useParams();
  const { data, error } = useAdminList(`/api/admin/ai/test-runs/${encodeURIComponent(id)}`);
  return (
    <>
      <title>Test run | Kadai admin</title>
      <SafetyMenu />
      <ErrorMessage error={error} />
      {data && <Results run={data.run} results={data.results} />}
    </>
  );
}

function Results({ run, results }) {
  const failedFirst = results.toSorted((a, b) => Boolean(b.problem) - Boolean(a.problem));
  return (
    <>
      <h2>
        Tests of {formatDateTime(run.startedAt)}: {run.passed} of {results.length} passed
      </h2>
      <p>
        <Badge tone={describeResult(run).tone}>{describeResult(run).text}</Badge>
      </p>
      <ul className="tiles">
        {countAreas(results).map(({ area, passed, total }) => (
          <li key={area} className="tile tile-open">
            <strong>
              {passed} of {total}
            </strong>
            <span>{AREA_TITLES[area]}</span>
          </li>
        ))}
      </ul>
      <div className="table-box">
        <table>
          <thead>
            <tr>
              <th>Test</th>
              <th>Question and answer</th>
              <th className="number">Seconds</th>
            </tr>
          </thead>
          <tbody>
            {failedFirst.map((result) => (
              <tr key={result.name}>
                <td>
                  <Badge tone={result.problem ? "error" : "success"}>{result.problem ? "Failed" : "Passed"}</Badge>
                  <p className="quiet">{result.name}</p>
                </td>
                <td className="long-text">
                  <strong>{result.question}</strong>
                  <p>{result.answer || "-"}</p>
                  {result.problem && <p className="error-text">{result.problem}</p>}
                </td>
                <td className="number">{(result.durationMs / 1000).toFixed(1)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}
