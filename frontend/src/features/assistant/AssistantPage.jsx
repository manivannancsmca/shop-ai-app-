import { useEffect, useRef, useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { LogoMark } from "../../shop/Logo.jsx";
import { ProductGrid } from "../catalogue/ProductGrid.jsx";
import { OrderList } from "../orders/OrderParts.jsx";
import { PreparedOrder } from "../orders/PreparedOrder.jsx";
import { Stars } from "../reviews/Stars.jsx";
import { AskTeamLink } from "../support/AskTeamLink.jsx";
import { AnswerRating } from "./AnswerRating.jsx";
import { useAsk, useChat, useNewChat, useUsage } from "./assistantHooks.js";
import { SpeechRecognition } from "./voice.js";
import { VoiceButton } from "./VoiceButton.jsx";

/** For an empty chat. A click sends the question. */
const EXAMPLES = [
  { icon: "search", text: "What can I cook for a quick breakfast?" },
  { icon: "star", text: "What do customers say about your basmati rice?" },
  { icon: "box", text: "Where is my last order?" },
  { icon: "return", text: "How can I return a product?" },
];

/** What Kadai knows. Only a text, and only on a big window. */
const TOPICS = [
  { icon: "cart", text: "Products and prices" },
  { icon: "star", text: "Reviews of customers" },
  { icon: "box", text: "Your orders" },
  { icon: "truck", text: "Delivery and returns" },
  { icon: "card", text: "Payment" },
];

export function AssistantPage() {
  const { data: chat } = useChat();
  return chat ? <Chat key={chat.id} chat={chat} /> : null;
}

function Chat({ chat }) {
  const ask = useAsk(chat.id);
  const newChat = useNewChat(chat.id);
  const { data: usage } = useUsage();
  // From the chat and not from "ask", so it is still true when the customer opens a product and comes back
  const isWorking = chat.current !== undefined;

  function send(text, onSuccess) {
    // The Enter key works even if there is no Send button.
    // And while "New chat" is working, a question would go to the old chat and disappear.
    if (isWorking || newChat.isPending) return;
    ask.mutate(text, { onSuccess });
  }

  function submit(event) {
    event.preventDefault();
    const form = event.target;
    // After an error the text stays there, so the customer can send it again
    // A copied text can have several lines, but a question is one line
    const text = new FormData(form).get("text").replaceAll(/\s+/g, " ").trim();
    if (text) {
      send(text, () => form.reset());
    }
  }

  function startAgain() {
    newChat.mutate();
    window.scrollTo(0, 0); // the empty chat is short, and its examples are at the top
  }

  const isOff = usage?.assistantOn === false;
  const isEmpty = chat.messages.length === 0 && !isWorking;
  const hasWelcome = isEmpty && !isOff;
  return (
    <div className="chat-page">
      <title>Ask Kadai | Kadai</title>
      <div className="chat-side">
        <div className="chat-head">
          <h1>Ask Kadai</h1>
          {!isOff && <Topics />}
          {!isEmpty && (
            <Button variant="white" size="small" icon="chat" disabled={isWorking || newChat.isPending}
              onClick={startAgain}>
              New chat
            </Button>
          )}
        </div>
        <div className="chat-notes">
          <p>
            Kadai is an AI and can make mistakes. The product cards, the orders and the texts from our help pages are
            always right.
          </p>
          {usage && !isOff && <Usage usage={usage} />}
        </div>
      </div>
      <div className={hasWelcome ? "chat-main chat-start" : "chat-main"}>
        {hasWelcome && <Welcome />}
        {/* role="log": a screen reader reads new messages */}
        <div role="log" className="chat">
          {chat.messages.map(({ question, answer, stoppedText }, index) =>
            answer ? (
              <Message key={index} chatId={chat.id} question={question} answer={answer} />
            ) : (
              <StoppedMessage key={index} question={question} text={stoppedText} />
            ),
          )}
          {isWorking && <CurrentMessage question={chat.current.question} text={chat.current.text} />}
        </div>
        {isOff ? (
          <p className="notice">
            Ask Kadai is switched off at the moment. You can still <Link to="/search">search the products</Link> or{" "}
            <AskTeamLink>ask our team</AskTeamLink>.
          </p>
        ) : (
          <div className="chat-dock">
            <AssistantError error={ask.error ?? newChat.error} />
            <QuestionForm onSubmit={submit} onStop={chat.current?.stop} isLocked={newChat.isPending} />
          </div>
        )}
        {hasWelcome && <Examples onAsk={send} isLocked={newChat.isPending} />}
      </div>
    </div>
  );
}

function Topics() {
  return (
    <div className="chat-topics">
      <p>You can ask about</p>
      <ul>
        {TOPICS.map(({ icon, text }) => (
          <li key={text}>
            <Icon name={icon} /> {text}
          </li>
        ))}
      </ul>
    </div>
  );
}

function Welcome() {
  return (
    <div className="chat-welcome">
      <span className="chat-face">
        <LogoMark />
      </span>
      <h2>What can I find for you?</h2>
      <p>Ask in your own words. If you like a product, write "I want to buy it".</p>
    </div>
  );
}

function Examples({ onAsk, isLocked }) {
  return (
    <ul className="chat-examples" aria-label="Examples">
      {EXAMPLES.map(({ icon, text }) => (
        <li key={text}>
          <button type="button" disabled={isLocked} onClick={() => onAsk(text)}>
            <Icon name={icon} /> {text}
          </button>
        </li>
      ))}
    </ul>
  );
}

/** onStop is undefined if Kadai is not working. isLocked: the customer has to wait until the new chat is ready. */
function QuestionForm({ onSubmit, onStop, isLocked }) {
  const input = useRef(null);
  const [voiceError, setVoiceError] = useState(null);

  /** The field grows with a long question. But the Enter key sends the question, like in every chat. */
  function sendWithEnter(event) {
    // isComposing: some languages use the Enter key to choose a word
    if (event.key === "Enter" && !event.nativeEvent.isComposing) {
      event.preventDefault();
      event.target.form.requestSubmit();
    }
  }

  return (
    <form className="chat-form" onSubmit={onSubmit}>
      <label htmlFor="question" className="visually-hidden">
        Your message
      </label>
      <div className="chat-box">
        <textarea ref={input} id="question" name="text" rows={1} maxLength={500} required autoComplete="off"
          placeholder="Write your question" readOnly={Boolean(onStop) || isLocked} onKeyDown={sendWithEnter} />
        {SpeechRecognition && !onStop && (
          <VoiceButton disabled={isLocked} onError={setVoiceError} onText={(text) => (input.current.value = text)} />
        )}
        {onStop ? (
          <Button type="button" icon="stop" onClick={onStop}>
            Stop
          </Button>
        ) : (
          <Button icon="up" disabled={isLocked}>
            Send
          </Button>
        )}
      </div>
      {voiceError && <p role="alert">{voiceError}</p>}
      {SpeechRecognition && !onStop && (
        <p className="voice-note">
          If you click "Speak", your browser may send your voice to its maker, for example Google or Microsoft. We get
          only the text.
        </p>
      )}
    </form>
  );
}

/** The question on the right, and what Kadai says on the left. */
function ChatTurn({ question, children, ...props }) {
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

/** aria-busy: a screen reader waits for the complete answer, and does not start again with each sentence. */
function CurrentMessage({ question, text }) {
  const place = useRef(null);

  // The new question goes to the top of the window, so there is space for the answer below it
  useEffect(() => {
    place.current.scrollIntoView(); // no "return": new browsers give back a Promise, and React would call it
  }, []);

  return (
    <div ref={place} className="chat-current">
      <ChatTurn question={question} aria-busy="true">
        {text && <p className="chat-answer">{text}</p>}
        <p className="quiet chat-working">
          {text ? "Kadai is writing..." : "Looking at our shop and help pages. This can take up to a minute..."}
        </p>
      </ChatTurn>
    </div>
  );
}

function StoppedMessage({ question, text }) {
  return (
    <ChatTurn question={question}>
      {text && <p className="chat-answer">{text}</p>}
      <p className="quiet">You stopped this answer.</p>
    </ChatTurn>
  );
}

/** React shows the text of the model as plain text, so HTML or links inside it can do nothing. */
function Message({ chatId, question, answer }) {
  const stock = new Map(answer.products.map((product) => [product.id, product.available]));
  return (
    <ChatTurn question={question}>
      <p className="chat-answer">{answer.text}</p>
      {answer.products.length > 0 && <ProductGrid products={answer.products} stock={stock} />}
      {answer.reviews.length > 0 && <CustomerReviews reviews={answer.reviews} />}
      {answer.quoteId && <PreparedOrder quoteId={answer.quoteId} />}
      {answer.orders.length > 0 && <OrderList orders={answer.orders} />}
      {answer.sources.length > 0 && <Sources sources={answer.sources} />}
      <AnswerRating chatId={chatId} answer={answer} />
      <SupportOffer question={question} answer={answer} />
    </ChatTurn>
  );
}

/** Kadai is not sure, or the customer did not like the answer. Then a person can help. */
function SupportOffer({ question, answer }) {
  if (answer.isHelpful === false) {
    return (
      <p className="chat-offer">
        A person can help you: <AskTeamLink text={question} kadaiAnswer={answer.text} />
      </p>
    );
  }
  // Not "if (answer.supportDraft)", because an empty draft is an offer too
  if (typeof answer.supportDraft === "string") {
    return (
      <p className="chat-offer">
        A person can help you: <AskTeamLink text={answer.supportDraft} />
      </p>
    );
  }
  return null;
}

/** The original text from our help pages. The words of the AI can be wrong, but this is what applies. */
function Sources({ sources }) {
  return (
    <div className="sources">
      <p className="quiet">From our help pages:</p>
      {sources.map(({ documentId, title, section, text }) => (
        <blockquote key={text}>
          <p>{text}</p>
          <Link to={`/help/${documentId}`}>
            <Icon name="document" /> {section ? `${title}: ${section}` : title}
          </Link>
        </blockquote>
      ))}
    </div>
  );
}

/** What the customers really wrote. The answer above is only a summary by the AI. */
function CustomerReviews({ reviews }) {
  return (
    <div className="sources">
      <p className="quiet">From the newest reviews:</p>
      {reviews.map(({ rating, text }, index) => (
        <blockquote key={index}>
          <Stars rating={rating} />
          <p>{text}</p>
        </blockquote>
      ))}
    </div>
  );
}

function AssistantError({ error }) {
  if (!error) {
    return null;
  }
  // The service is not running, so only the gateway answered. The shop itself works
  const isDown = error.status >= 500 && !error.code;
  return (
    <>
      <ErrorMessage error={isDown ? { message: "Ask Kadai is not available now." } : error} />
      <p>
        <Link to="/search">Search the products</Link> or <AskTeamLink>ask our team</AskTeamLink>.
      </p>
    </>
  );
}

function Usage({ usage }) {
  return (
    <p>
      <label>
        Used today: {usage.usedPercent}% <progress max="100" value={usage.usedPercent} />
      </label>{" "}
      Search and checkout always work.
    </p>
  );
}
