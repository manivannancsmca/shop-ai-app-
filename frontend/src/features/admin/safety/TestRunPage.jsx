import { useParams } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../../shared/formatters.js";
import { Breadcrumb } from "../../../shop/Breadcrumb.jsx";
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
      <Breadcrumb links={[{ to: "/admin/ai-safety/tests", text: "Quality tests" }]} current={formatDateTime(run.startedAt)} />
      <div className="order-title">
        <h2>
          {run.passed} of {results.length} tests passed
        </h2>
        <Badge tone={describeResult(run).tone}>{describeResult(run).text}</Badge>
      </div>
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
      <section className="card list-box test-results">
        <ul className="item-list">
          {failedFirst.map((result) => (
            <li key={result.name}>
              <div className="item-head">
                <strong className="review-text">{result.question}</strong>
                <Badge tone={result.problem ? "error" : "success"}>{result.problem ? "Failed" : "Passed"}</Badge>
                <span className="quiet">
                  {result.name}, {(result.durationMs / 1000).toFixed(1)} seconds
                </span>
              </div>
              <p className="review-text">{result.answer || "No answer"}</p>
              {result.problem && <p className="error-text">{result.problem}</p>}
            </li>
          ))}
        </ul>
      </section>
    </>
  );
}
