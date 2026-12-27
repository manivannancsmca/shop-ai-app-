import { useParams } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../../shared/formatters.js";
import { Breadcrumb } from "../../../shop/Breadcrumb.jsx";
import { Loading } from "../../../shop/Loading.jsx";
import { useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { share } from "../dashboard/reportMath.js";
import { CountBar } from "./CountBar.jsx";
import { SafetyPage } from "./SafetyPage.jsx";
import { AREA_TITLES, compareResults, countAreas, describeResult } from "./safetyTexts.js";

/** One test run with all questions and answers. */
export function TestRunPage() {
  const { id } = useParams();
  const { data, error } = useAdminList(`/api/admin/ai/test-runs/${encodeURIComponent(id)}`);
  return (
    <SafetyPage title="Test run" side={data && <RunSummary run={data.run} results={data.results} />}
      above={data && (
        <Breadcrumb links={[{ to: "/admin/ai-safety/tests", text: "Quality tests" }]} current={formatDateTime(data.run.startedAt)} />
      )}>
      <ErrorMessage error={error} />
      {!data && !error && <Loading shape="table" />}
      {data && <Results results={data.results} />}
    </SafetyPage>
  );
}

function RunSummary({ run, results }) {
  return (
    <>
      <section className="card">
        <h2>
          {run.passed} of {results.length} tests passed
        </h2>
        <Badge tone={describeResult(run).tone}>{describeResult(run).text}</Badge>
        <ul>
          {countAreas(results).map(({ area, passed, total }) => (
            <li key={area}>
              <CountBar title={AREA_TITLES[area]} text={`${passed} of ${total}`} percent={share(passed, total)} />
            </li>
          ))}
        </ul>
      </section>
      {run.judgedBad != null && (
        <p className="quiet ai-note">
          The judge, a second AI model, did not like {run.judgedBad} of {results.length} answers. It makes mistakes too, so
          read these answers yourself. It does not change what passed.
        </p>
      )}
    </>
  );
}

function Results({ results }) {
  return (
    <section className="card list-box">
      <ul className="item-list" tabIndex={0} aria-label="Answers">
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
  );
}
