import { CopyButton } from "../../shop/CopyButton.jsx";
import { LogoMark } from "../../shop/Logo.jsx";

/** The question on the right, and what Kadai says on the left. */
export function ChatTurn({ question, children, ...props }) {
  return (
    <article className="chat-turn" {...props}>
      <div className="chat-question-line">
        <CopyButton name="Copy question" onlyIcon getText={() => question} />
        <p className="chat-question">{question}</p>
      </div>
      <div className="chat-reply">
        <span className="chat-face">
          <LogoMark />
        </span>
        <div>{children}</div>
      </div>
    </article>
  );
}
