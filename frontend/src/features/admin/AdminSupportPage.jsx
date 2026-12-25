import { useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { SUPPORT_TITLES, SUPPORT_TONES } from "../support/supportTexts.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";

const TABS = [["", "All"], ...Object.entries(SUPPORT_TITLES)];

/** Questions of customers that "Ask Kadai" could not answer. */
export function AdminSupportPage() {
  const address = useListAddress();
  const filter = new URLSearchParams({ page: address.page, size: address.size });
  if (address.status) filter.set("status", address.status);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/support-requests", filter);

  return (
    <>
      <title>Questions | Kadai admin</title>
      <h1>Questions</h1>
      <p className="quiet">
        The customer gets your answer by email. Does the same question come often? Then write it into a{" "}
        <Link to="/admin/documents">help document</Link>, and Ask Kadai can answer it.
      </p>
      <ListBox name="Questions" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={TABS}
        list={data} emptyText="There are no questions here.">
        <ul className="item-list" aria-busy={isPlaceholderData}>
          {data?.requests.map((question) => (
            <Question key={question.id} question={question} />
          ))}
        </ul>
      </ListBox>
    </>
  );
}

function Question({ question }) {
  const [isAnswering, setIsAnswering] = useState(false);
  return (
    <li>
      <div className="item-head">
        <strong>{question.number}</strong>
        <Badge tone={SUPPORT_TONES[question.status]}>{SUPPORT_TITLES[question.status]}</Badge>
        <span className="quiet">{formatDateTime(question.createdAt)}</span>
        <Link to={`/admin/customers/${question.customerId}`}>Open the customer</Link>
      </div>
      <p className="review-text">{question.text}</p>
      {question.kadaiAnswer && <p className="quiet review-text">Ask Kadai said: {question.kadaiAnswer}</p>}
      {question.answer && (
        <blockquote className="our-answer">
          <p className="review-text">{question.answer}</p>
          <p className="quiet">Our answer, {formatDateTime(question.answeredAt)}</p>
        </blockquote>
      )}
      {!question.answer && isAnswering && <AnswerForm question={question} onClose={() => setIsAnswering(false)} />}
      {!question.answer && !isAnswering && (
        <button className="button button-small" aria-label={`Answer ${question.number}`} onClick={() => setIsAnswering(true)}>
          Answer
        </button>
      )}
    </li>
  );
}

function AnswerForm({ question, onClose }) {
  const answer = useAdminChange("POST", `/api/admin/support-requests/${question.id}/answer`);

  function submit(event) {
    event.preventDefault();
    answer.mutate({ answer: new FormData(event.target).get("answer") });
  }

  return (
    <form onSubmit={submit}>
      <Field as="textarea" label={`Answer to ${question.number}`} name="answer" rows={4} maxLength={1000}
        error={answer.error?.fieldErrors?.answer} autoFocus />
      <ErrorMessage error={answer.error} />
      <div className="row-actions">
        <button className="button button-small" disabled={answer.isPending}>
          Send answer
        </button>
        <button type="button" className="link-button" onClick={onClose}>
          Cancel
        </button>
      </div>
    </form>
  );
}
