import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { SUPPORT_TITLES, SUPPORT_TONES } from "../support/supportTexts.js";
import { useAdminChange, useConversation } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { markSaved, markUnsaved, PanelHead } from "./SidePanel.jsx";

/** One question in the side panel: what the customer asked, what Ask Kadai said, and our answer. */
export function AnswerQuestion({ question, close, onSent }) {
  return (
    <>
      <PanelHead title={question.number} close={close}>
        <p className="quiet">
          {formatDateTime(question.createdAt)}
          <Badge tone={SUPPORT_TONES[question.status]}>{SUPPORT_TITLES[question.status]}</Badge>
          <Link to={`/admin/customers/${question.customerId}`}>Open the customer</Link>
        </p>
      </PanelHead>
      {question.answer ? (
        <div className="panel-body">
          <QuestionTexts question={question} />
          <blockquote className="our-answer">
            <p className="review-text">{question.answer}</p>
            <p className="quiet">Our answer, {formatDateTime(question.answeredAt)}</p>
          </blockquote>
        </div>
      ) : (
        <AnswerForm question={question} close={close} onSent={onSent} />
      )}
    </>
  );
}

function QuestionTexts({ question }) {
  return (
    <>
      {question.firstId && <EarlierTexts question={question} />}
      <section className="panel-box text-box">
        <h3>{question.firstId ? "The customer writes back" : "Question"}</h3>
        <p className="review-text">{question.text}</p>
      </section>
      {question.kadaiAnswer && (
        <section className="panel-box text-box">
          <h3>Ask Kadai said</h3>
          <p className="quiet review-text">{question.kadaiAnswer}</p>
        </section>
      )}
    </>
  );
}

/** So the admin knows what the customer writes about. */
function EarlierTexts({ question }) {
  const { data, error } = useConversation(question);

  return (
    <section className="panel-box text-box">
      <h3>Before that, in S-{question.firstId}</h3>
      <ErrorMessage error={error} />
      {!data && !error && <p className="quiet">Loading...</p>}
      {data
        ?.filter((earlier) => earlier.id < question.id)
        .map((earlier) => (
          <div key={earlier.id} className="earlier-text">
            <p className="review-text">{earlier.text}</p>
            <p className="quiet">Customer, {formatDateTime(earlier.createdAt)}</p>
            <blockquote className="our-answer">
              <p className="review-text">{earlier.answer}</p>
              <p className="quiet">Our answer, {formatDateTime(earlier.answeredAt)}</p>
            </blockquote>
          </div>
        ))}
    </section>
  );
}

function AnswerForm({ question, close, onSent }) {
  const answer = useAdminChange("POST", `/api/admin/support-requests/${question.id}/answer`, onSent);

  function submit(event) {
    event.preventDefault();
    const form = event.target;
    const closePanel = () => {
      markSaved(form);
      close();
    };
    answer.mutate({ answer: new FormData(form).get("answer") }, { onSuccess: closePanel });
  }

  return (
    <form className="panel-form" onSubmit={submit} onInput={markUnsaved}>
      <div className="panel-body">
        <QuestionTexts question={question} />
        <div className="panel-box">
          <Field as="textarea" label="Your answer. The customer gets it by email" name="answer" rows={7} maxLength={1000}
            error={answer.error?.fieldErrors?.answer} data-focus />
        </div>
      </div>
      <footer className="panel-foot">
        <ErrorMessage error={answer.error} />
        <button type="button" className="button button-white" onClick={close}>
          Cancel
        </button>
        <button className="button" disabled={answer.isPending}>
          Send answer
        </button>
      </footer>
    </form>
  );
}
