import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useLocation, useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { Pagination } from "../../shop/Pagination.jsx";
import { SUPPORT_TITLES, SUPPORT_TONES } from "./supportTexts.js";

const SUPPORT = ["support"];

export function SupportPage() {
  const location = useLocation();
  return (
    <>
      <title>Ask our team | Kadai</title>
      <h1>Ask our team</h1>
      <p>A person reads your question. You get the answer by email, and you also find it on this page.</p>
      {/* "key" makes an empty form after the question was sent */}
      <QuestionForm key={location.key} draft={location.state} />
      <OwnQuestions />
    </>
  );
}

/** @param {{draft: {text: string, kadaiAnswer: string | null} | null}} props from AskTeamLink, null if the customer came another way */
function QuestionForm({ draft }) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const send = useMutation({
    mutationFn: (text) =>
      request("POST", "/api/support-requests", { text, kadaiAnswer: draft?.kadaiAnswer?.slice(0, 2000) }),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: SUPPORT });
      navigate("/support", { replace: true, state: null }); // forget the draft
    },
  });

  function submit(event) {
    event.preventDefault();
    send.mutate(new FormData(event.target).get("text"));
  }

  return (
    <form className="support-form" onSubmit={submit}>
      <Field as="textarea" label="Your question" name="text" rows={5} maxLength={1000} defaultValue={draft?.text}
        error={send.error?.fieldErrors?.text} />
      {draft?.kadaiAnswer && <p className="quiet">We also send the answer of Ask Kadai, so our team sees what was wrong.</p>}
      <p className="quiet">Is it about an order? Please write its number, for example KD-12. Never write your password or card number.</p>
      <ErrorMessage error={send.error} />
      <Button disabled={send.isPending}>Send question</Button>
    </form>
  );
}

function OwnQuestions() {
  const [page, setPage] = useState(0);
  const { data, error } = useQuery({
    queryKey: [...SUPPORT, page],
    queryFn: () => request("GET", `/api/support-requests?page=${page}`),
  });

  return (
    <section>
      <h2>Your questions</h2>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>You have no questions yet.</p>}
      <ul className="message-list">
        {data?.requests.map((question) => (
          <li key={question.id}>
            <h3>
              {question.number}{" "}
              <span className={`badge badge-${SUPPORT_TONES[question.status]}`}>{SUPPORT_TITLES[question.status]}</span>
            </h3>
            <p className="quiet">{formatDateTime(question.createdAt)}</p>
            <p className="review-text">{question.text}</p>
            {question.answer && (
              <div className="sources">
                <blockquote>
                  <p className="review-text">{question.answer}</p>
                  <p className="quiet">Our team, {formatDateTime(question.answeredAt)}</p>
                </blockquote>
              </div>
            )}
          </li>
        ))}
      </ul>
      {data && (
        <Pagination page={page} size={data.size} total={data.total} onChange={setPage} previousText="Newer" nextText="Older" />
      )}
    </section>
  );
}
