import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { Field } from "../../../shared/Field.jsx";
import { formatDateTime, formatNumber } from "../../../shared/formatters.js";
import { useAdminChange, useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { PageButtons } from "../PageButtons.jsx";
import { SafetyMenu } from "./SafetyMenu.jsx";
import { REASON_TITLES } from "./safetyTexts.js";

/** Answers of "Ask Kadai" that customers did not like. */
export function FlaggedAnswersPage() {
  const [params, setParams] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/ai/flagged-answers", params);
  const { data: report } = useAdminList("/api/admin/ai/safety", "days=30");

  return (
    <>
      <title>Flagged answers | Kadai admin</title>
      <SafetyMenu />
      {report && (
        <p>
          In the last 30 days, customers found <strong>{formatNumber(report.helpful)}</strong> answers helpful and{" "}
          <strong>{formatNumber(report.notHelpful)}</strong> not helpful.
        </p>
      )}
      <p className="quiet">
        We do not save who asked. We hide emails, phone numbers and order numbers, and delete the texts after 30 days.
      </p>
      <div className="admin-filters">
        <Field as="select" label="Show" value={params.get("checked") ?? "false"}
          onChange={(event) => setParams({ checked: event.target.value })}>
          <option value="false">To check</option>
          <option value="true">Already checked</option>
        </Field>
      </div>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>There are no answers here.</p>}
      {data?.answers.map((answer) => (
        <FlaggedAnswer key={answer.id} answer={answer} />
      ))}
      {data && <PageButtons list={data} />}
    </>
  );
}

function FlaggedAnswer({ answer }) {
  const check = useAdminChange("POST", `/api/admin/ai/flagged-answers/${answer.id}/check`);
  return (
    <article className="card safety-text">
      <p>
        <Badge tone={answer.reason === "UNSAFE" ? "error" : "warning"}>{REASON_TITLES[answer.reason]}</Badge>{" "}
        <span className="quiet">{formatDateTime(answer.occurredAt)}</span>
      </p>
      <h2>{answer.question}</h2>
      <p>{answer.answer}</p>
      <ErrorMessage error={check.error} />
      {!answer.checked && (
        <button className="button button-white" disabled={check.isPending} onClick={() => check.mutate()}>
          Mark as checked
        </button>
      )}
    </article>
  );
}
