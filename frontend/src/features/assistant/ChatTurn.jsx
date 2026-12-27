import { LogoMark } from "../../shop/Logo.jsx";

/** The question on the right, and what Kadai says on the left. */
export function ChatTurn({ question, children, ...props }) {
  return (
    <article className="chat-turn" {...props}>
      <p className="chat-question">{question}</p>
      <div className="chat-reply">
        <span className="chat-face">
          <LogoMark />
        </span>
        <div>{children}</div>
      </div>
    </article>
  );
}
