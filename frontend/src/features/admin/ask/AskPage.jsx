import { useEffect, useRef } from "react";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { Button } from "../../../shop/Button.jsx";
import { Icon } from "../../../shop/Icon.jsx";
import { AnswerActions } from "../../assistant/AnswerActions.jsx";
import { ChatTurn } from "../../assistant/ChatTurn.jsx";
import { QuestionForm, readQuestion } from "../../assistant/QuestionForm.jsx";
import { useAskAdmin, useAskChat, useForgetWord, useNewAskChat } from "./askHooks.js";
import { TOPIC_TITLES } from "./askTexts.js";
import { ShopAnswer } from "./ShopAnswer.jsx";

/** For an empty chat. A click sends the question. */
const EXAMPLES = [
  { icon: "bell", text: "What do I have to do today?" },
  { icon: "chart", text: "How much did we sell last week?" },
  { icon: "box", text: "Which orders must be packed?" },
  { icon: "shelf", text: "Which products are low in stock?" },
  { icon: "star", text: "Show me bad reviews" },
  { icon: "coupon", text: "How do I create a coupon?" },
];

/** Ask Kadai for admins. It only reads: a wrong answer of the AI can never change the shop. */
export function AskPage() {
  const { data: turns = [] } = useAskChat();
  const ask = useAskAdmin();
  const startAgain = useNewAskChat();
  const isWorking = ask.isPending && !ask.variables.turn; // with "turn", the admin only corrects an answer
  const isSending = useRef(false);

  function send(question, onSuccess) {
    // ask.isPending changes only when React draws the page again. The Enter key can be faster, and would send it twice
    if (isSending.current) return;
    isSending.current = true;
    ask.mutate(question, { onSuccess, onSettled: () => (isSending.current = false) });
  }

  function submit(event) {
    event.preventDefault();
    const form = event.target;
    const text = readQuestion(form);
    if (text) {
      send({ text }, () => form.reset()); // after an error the text stays there
    }
  }

  return (
    <div className="ask-page">
      <title>Ask Kadai | Kadai admin</title>
      <div className="ai-head">
        <div>
          <h1>Ask Kadai</h1>
          <p className="quiet ai-note">
            The AI only reads your question. All numbers and names come from the shop. Kadai cannot change anything.
          </p>
        </div>
        {turns.length > 0 && (
          <Button variant="white" size="small" icon="chat" disabled={ask.isPending} onClick={startAgain}>
            New chat
          </Button>
        )}
      </div>
      {turns.length === 0 && !isWorking && <Examples onAsk={(text) => send({ text })} />}
      {/* role="log": a screen reader reads new messages */}
      <div role="log" className="chat">
        {turns.map((turn, index) => (
          <Turn key={turn.id} turn={turn} isLast={index === turns.length - 1 && !isWorking}
            isLocked={ask.isPending} onAsk={send} />
        ))}
        {isWorking && <WorkingTurn question={ask.variables.text} />}
      </div>
      <div className="chat-dock">
        <ErrorMessage error={ask.error} />
        <QuestionForm onSubmit={submit} isLocked={ask.isPending} />
      </div>
    </div>
  );
}

function Examples({ onAsk }) {
  return (
    <section>
      <h2>What do you want to know?</h2>
      <ul className="chat-examples" aria-label="Examples">
        {EXAMPLES.map(({ icon, text }) => (
          <li key={text}>
            <button type="button" onClick={() => onAsk(text)}>
              <Icon name={icon} /> {text}
            </button>
          </li>
        ))}
      </ul>
    </section>
  );
}

/** "chat-current" is high, so the new question can be at the top of the window. */
function Turn({ turn, isLast, isLocked, onAsk }) {
  const forgetWord = useForgetWord(turn.id);
  return (
    <div className={isLast ? "chat-current" : undefined}>
      <ChatTurn question={turn.question}>
        <ShopAnswer understood={turn.understood} onForgetWord={forgetWord} />
        <AnswerActions>
          <OtherTopics turn={turn} isLocked={isLocked} onAsk={onAsk} />
        </AnswerActions>
      </ChatTurn>
    </div>
  );
}

/** The AI can understand a question wrong. Then one click shows the right answer. */
function OtherTopics({ turn, isLocked, onAsk }) {
  const { topic, sure, others } = turn.understood;
  const topics = sure || topic === "OTHER" ? others : [topic, ...others];
  if (topics.length === 0) {
    return null;
  }
  return (
    <div className="ask-topics">
      {sure && topic !== "OTHER" && <span className="quiet">Or did you mean</span>}
      {topics.map((other) => (
        <button key={other} type="button" disabled={isLocked}
          onClick={() => onAsk({ text: turn.question, turn, topic: other })}>
          {TOPIC_TITLES[other]}
        </button>
      ))}
    </div>
  );
}

function WorkingTurn({ question }) {
  const place = useRef(null);

  useEffect(() => {
    place.current.scrollIntoView(); // no "return": new browsers give back a Promise, and React would call it
  }, []);

  return (
    <div ref={place} className="chat-current">
      <ChatTurn question={question} aria-busy="true">
        <p className="quiet chat-working">Kadai reads your question...</p>
      </ChatTurn>
    </div>
  );
}
