import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { Field } from "../../../shared/Field.jsx";
import { formatDateTime, formatNumber } from "../../../shared/formatters.js";
import { useAdminChange, useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { PageButtons } from "../PageButtons.jsx";
import { SafetyMenu } from "./SafetyMenu.jsx";

/** Some answers of "Ask Kadai", picked by chance. The admin says if they are good. */
export function PickedAnswersPage() {
  const [params, setParams] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/ai/picked-answers", params);
  const checked = data ? data.good + data.bad : 0;

  return (
    <>
      <title>Random check | Kadai admin</title>
      <SafetyMenu />
      {checked > 0 && (
        <p>
          In the last 30 days, <strong>{formatNumber(data.good)}</strong> of <strong>{formatNumber(checked)}</strong>{" "}
          checked answers were good.
        </p>
      )}
      <p className="quiet">
        Most customers do not tell us about a bad answer. So we pick 2 of 100 answers by chance, and you check them. We
        do not save who asked, and delete the texts after 30 days.
      </p>
      <div className="admin-filters">
        <Field as="select" label="Show" value={params.get("good") ?? ""} required={false}
          onChange={(event) => setParams(event.target.value ? { good: event.target.value } : {})}>
          <option value="">To check</option>
          <option value="true">Good</option>
          <option value="false">Bad</option>
        </Field>
      </div>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>There are no answers here.</p>}
      {data?.answers.map((answer) => (
        <PickedAnswer key={answer.id} answer={answer} />
      ))}
      {data && <PageButtons list={data} />}
    </>
  );
}

function PickedAnswer({ answer }) {
  const decide = useAdminChange("PUT", `/api/admin/ai/picked-answers/${answer.id}/decision`);
  return (
    <article className="card safety-text">
      <p>
        {answer.good !== null && (
          <Badge tone={answer.good ? "success" : "error"}>{answer.good ? "Good" : "Bad"}</Badge>
        )}{" "}
        <span className="quiet">{formatDateTime(answer.occurredAt)}</span>
      </p>
      <h2>{answer.question}</h2>
      <p>{answer.answer}</p>
      <ErrorMessage error={decide.error} />
      <p>
        {answer.good !== true && (
          <button className="button button-white" disabled={decide.isPending} onClick={() => decide.mutate({ good: true })}>
            Good answer
          </button>
        )}{" "}
        {answer.good !== false && (
          <button className="button button-white" disabled={decide.isPending} onClick={() => decide.mutate({ good: false })}>
            Bad answer
          </button>
        )}
      </p>
    </article>
  );
}
