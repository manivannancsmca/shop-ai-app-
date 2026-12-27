import { useRef } from "react";
import { CopyButton } from "../../shop/CopyButton.jsx";
import { readAnswer } from "./readAnswer.js";

/** The line below an answer: the copy button, and next to it what the page needs. It must be directly in a ChatTurn. */
export function AnswerActions({ children }) {
  const place = useRef(null);
  return (
    <div ref={place} className="chat-actions">
      <CopyButton name="Copy answer" getText={() => readAnswer(place.current.parentElement)} />
      {children}
    </div>
  );
}
