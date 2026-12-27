import { keepPreviousData, useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { Pagination } from "../../shop/Pagination.jsx";
import { SUPPORT_TITLES, SUPPORT_TONES } from "./supportTexts.js";

const SUPPORT = ["support"];

const PAGE_SIZE = 6; // the questions are lines, so a page fits in one window

/** The form on the left, and the questions with their answers on the right. */
export function SupportPage() {
  const location = useLocation();
  const [sentNumber, setSentNumber] = useState(null);
  const [page, setPage] = useState(0);
  const sentMessage = useRef(null);

  function showSent(number) {
    setSentNumber(number);
    setPage(0); // the new question is the first one there
  }

  // The form is new after sending, so the clicked button is gone. The keyboard continues at the message
  useEffect(() => {
    if (sentNumber) {
      sentMessage.current.focus();
    }
  }, [sentNumber]);

  return (
    <>
      <title>Ask our team | Kadai</title>
      <div className="cart-head">
        <div>
          <h1>Ask our team</h1>
          <p className="quiet">
            A person reads your question. You get the answer by email, and you also find it on this page. We delete a
            question 180 days after our answer.
          </p>
        </div>
        <Link className="more-link" to="/help">
          Look at the help pages <Icon name="arrow" />
        </Link>
      </div>
      <div className="support-layout">
        <div className="card">
          <p ref={sentMessage} role="status" tabIndex={-1} className="support-sent">
            {sentNumber && `We got your question ${sentNumber}. We write you an email when the answer is there.`}
          </p>
          {/* "key" makes an empty form after the question was sent */}
          <QuestionForm key={location.key} draft={location.state} onSending={() => setSentNumber(null)} onSent={showSent} />
        </div>
        <OwnQuestions page={page} onPageChange={setPage} />
      </div>
    </>
  );
}

/** @param {{draft: {text: string, kadaiAnswer: string | null} | null}} props from AskTeamLink, null if the customer came another way */
function QuestionForm({ draft, onSending, onSent }) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const send = useMutation({
    mutationFn: (text) =>
      request("POST", "/api/support-requests", { text, kadaiAnswer: draft?.kadaiAnswer?.slice(0, 2000) }),
    onSuccess: ({ number }) => {
      onSent(number);
      queryClient.invalidateQueries({ queryKey: SUPPORT });
      navigate("/support", { replace: true, state: null }); // forget the draft
    },
  });

  function submit(event) {
    event.preventDefault();
    onSending();
    send.mutate(new FormData(event.target).get("text"));
  }

  return (
    <form onSubmit={submit}>
      <Field as="textarea" label="Your question" name="text" rows={6} maxLength={1000} defaultValue={draft?.text}
        placeholder="What do you want to know?" error={send.error?.fieldErrors?.text} />
      <ErrorMessage error={send.error} />
      <Button disabled={send.isPending}>Send question</Button>
      <ul className="summary-notes">
        {draft?.kadaiAnswer && (
          <li>
            <Icon name="chat" /> We also send the answer of Ask Kadai, so our team sees what was wrong.
          </li>
        )}
        <li>
          <Icon name="box" /> Is it about an order? Please write its number, for example KD-12.
        </li>
        <li>
          <Icon name="lock" /> Never write your password or card number.
        </li>
      </ul>
    </form>
  );
}

function OwnQuestions({ page, onPageChange }) {
  const { data, error } = useQuery({
    queryKey: [...SUPPORT, page],
    queryFn: () => request("GET", `/api/support-requests?page=${page}&size=${PAGE_SIZE}`),
    placeholderData: keepPreviousData, // the old lines stay until the next page is there
  });

  return (
    <section className="card support-questions">
      <h2>Your questions</h2>
      <ErrorMessage error={error} />
      {!data && !error && <Loading shape="lines" />}
      {data?.total === 0 && <EmptyState icon="question" text="You have no questions yet." />}
      <ul>
        {data?.requests.map((question, index) => (
          <li key={question.id}>
            <QuestionLine question={question} isOpen={index === 0} />
          </li>
        ))}
      </ul>
      {data && (
        <Pagination page={page} size={data.size} total={data.total} onChange={onPageChange} previousText="Newer"
          nextText="Older" />
      )}
    </section>
  );
}

/** One line with the start of the question. A click shows all of it, and the answer. */
function QuestionLine({ question, isOpen }) {
  return (
    <details open={isOpen}>
      <summary>
        <h3>{question.text}</h3>
        <span className={`badge badge-${SUPPORT_TONES[question.status]}`}>{SUPPORT_TITLES[question.status]}</span>
        <Icon name="down" />
        <span className="quiet">
          <span className="question-number">{question.number}, </span>
          {formatDateTime(question.createdAt)}
        </span>
      </summary>
      {question.answer ? (
        <div className="support-answer">
          <p className="review-text">{question.answer}</p>
          <p className="quiet">Our team, {formatDateTime(question.answeredAt)}</p>
        </div>
      ) : (
        <p className="quiet">Our team did not answer yet. You get an email when the answer is there.</p>
      )}
    </details>
  );
}
