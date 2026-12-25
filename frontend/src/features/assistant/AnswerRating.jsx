import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { useRateAnswer } from "./assistantHooks.js";

const REASONS = {
  WRONG: "It is wrong",
  OFF_TOPIC: "It does not answer my question",
  UNSAFE: "It is rude or dangerous",
};

/** "Was this answer helpful?" An answer can be rated once. */
export function AnswerRating({ chatId, answer }) {
  const [askReason, setAskReason] = useState(false);
  const rate = useRateAnswer(chatId, answer.answerId);

  if (answer.isRated) {
    return (
      <p className="quiet" role="status">
        Thank you. This helps us to make Kadai better.
      </p>
    );
  }
  return (
    <div className="answer-rating">
      {askReason ? (
        <>
          <p>What is the problem?</p>
          {Object.entries(REASONS).map(([reason, title]) => (
            <button key={reason} className="link-button" disabled={rate.isPending}
              onClick={() => rate.mutate({ helpful: false, reason })}>
              {title}
            </button>
          ))}
          <p className="quiet">Our team can then read this question and the answer, but not your name.</p>
        </>
      ) : (
        <>
          <span className="quiet">Was this answer helpful?</span>
          <button className="link-button" disabled={rate.isPending} onClick={() => rate.mutate({ helpful: true })}>
            Yes
          </button>
          <button className="link-button" disabled={rate.isPending} onClick={() => setAskReason(true)}>
            No
          </button>
        </>
      )}
      <ErrorMessage error={rate.error} />
    </div>
  );
}
