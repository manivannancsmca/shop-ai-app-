import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { SUPPORT_TITLES, SUPPORT_TONES } from "../support/supportTexts.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { PageButtons } from "./PageButtons.jsx";

/** Questions of customers that "Ask Kadai" could not answer. */
export function AdminSupportPage() {
  const [params, setParams] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/support-requests", params);

  function chooseStatus(event) {
    setParams(event.target.value ? { status: event.target.value } : {});
  }

  return (
    <>
      <title>Questions | Kadai admin</title>
      <h1>Questions</h1>
      <p className="quiet">
        The customer gets your answer by email. Does the same question come often? Then write it into a{" "}
        <Link to="/admin/documents">help document</Link>, and Ask Kadai can answer it.
      </p>
      <div className="admin-filters">
        <Field as="select" label="Status" value={params.get("status") ?? ""} onChange={chooseStatus} required={false}>
          <option value="">All</option>
          {Object.entries(SUPPORT_TITLES).map(([status, title]) => (
            <option key={status} value={status}>
              {title}
            </option>
          ))}
        </Field>
      </div>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>There are no questions here.</p>}
      {data?.requests.map((question) => (
        <Question key={question.id} question={question} />
      ))}
      {data && <PageButtons list={data} />}
    </>
  );
}

function Question({ question }) {
  return (
    <article className="card safety-text">
      <p>
        <strong>{question.number}</strong> <Badge tone={SUPPORT_TONES[question.status]}>{SUPPORT_TITLES[question.status]}</Badge>{" "}
        <span className="quiet">{formatDateTime(question.createdAt)}</span>{" "}
        <Link to={`/admin/customers/${question.customerId}`}>Open the customer</Link>
      </p>
      <p>{question.text}</p>
      {question.kadaiAnswer && <p className="quiet">Ask Kadai said: {question.kadaiAnswer}</p>}
      {question.answer ? (
        <div className="sources">
          <blockquote>
            <p>{question.answer}</p>
            <p className="quiet">Our answer, {formatDateTime(question.answeredAt)}</p>
          </blockquote>
        </div>
      ) : (
        <AnswerForm question={question} />
      )}
    </article>
  );
}

function AnswerForm({ question }) {
  const answer = useAdminChange("POST", `/api/admin/support-requests/${question.id}/answer`);

  function submit(event) {
    event.preventDefault();
    answer.mutate({ answer: new FormData(event.target).get("answer") });
  }

  return (
    <form onSubmit={submit}>
      <Field as="textarea" label={`Answer to ${question.number}`} name="answer" rows={4} maxLength={1000}
        error={answer.error?.fieldErrors?.answer} />
      <ErrorMessage error={answer.error} />
      <button className="button" disabled={answer.isPending}>
        Send answer
      </button>
    </form>
  );
}
