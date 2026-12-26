import { useParams } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../../shared/formatters.js";
import { Breadcrumb } from "../../../shop/Breadcrumb.jsx";
import { useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { SafetyMenu } from "./SafetyMenu.jsx";
import { AREA_TITLES, compareResults, countAreas, describeResult } from "./safetyTexts.js";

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
  return (
    <>
      <Breadcrumb links={[{ to: "/admin/ai-safety/tests", text: "Quality tests" }]} current={formatDateTime(run.startedAt)} />
      <div className="order-title">
        <h2>
          {run.passed} of {results.length} tests passed
        </h2>
        <Badge tone={describeResult(run).tone}>{describeResult(run).text}</Badge>
      </div>
      {run.judgedBad != null && (
        <p className="quiet">
          The judge, a second AI model, did not like {run.judgedBad} of {results.length} answers. It makes mistakes too, so
          read these answers yourself. It does not change what passed.
        </p>
      )}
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
          {results.toSorted(compareResults).map((result) => (
            <li key={result.name}>
              <div className="item-head">
                <strong className="review-text">{result.question}</strong>
                <Badge tone={result.problem ? "error" : "success"}>{result.problem ? "Failed" : "Passed"}</Badge>
                {result.judgeVerdict === "BAD" && <Badge tone="warning">Judge: bad answer</Badge>}
                <span className="quiet">
                  {result.name}, {(result.durationMs / 1000).toFixed(1)} seconds
                </span>
              </div>
              <p className="review-text">{result.answer || "No answer"}</p>
              {result.problem && <p className="error-text">{result.problem}</p>}
              {result.judgeVerdict === "BAD" && <p className="quiet">The judge says: {result.judgeReason}</p>}
            </li>
          ))}
        </ul>
      </section>
    </>
  );
}
