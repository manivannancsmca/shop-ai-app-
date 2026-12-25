import { useRef, useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { ProductGrid } from "../catalogue/ProductGrid.jsx";
import { OrderList } from "../orders/OrderParts.jsx";
import { PreparedOrder } from "../orders/PreparedOrder.jsx";
import { Stars } from "../reviews/Stars.jsx";
import { AskTeamLink } from "../support/AskTeamLink.jsx";
import { AnswerRating } from "./AnswerRating.jsx";
import { useAsk, useChat, useNewChat, useUsage } from "./assistantHooks.js";
import { SpeechRecognition } from "./voice.js";
import { VoiceButton } from "./VoiceButton.jsx";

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

  function send(event) {
    event.preventDefault();
    // The Enter key works even if there is no Send button.
    // And while "New chat" is working, a question would go to the old chat and disappear.
    if (isWorking || newChat.isPending) return;
    const form = event.target;
    // After an error the text stays there, so the customer can send it again
    ask.mutate(new FormData(form).get("text"), { onSuccess: () => form.reset() });
  }

  return (
    <>
      <title>Ask Kadai | Kadai</title>
      <div className="section-title">
        <h1>Ask Kadai</h1>
        <button className="link-button" disabled={isWorking || newChat.isPending} onClick={() => newChat.mutate()}>
          New chat
        </button>
      </div>
      <p className="quiet">
        Ask about our products, what customers say about them, your orders, delivery, returns, warranty or payment in your own words. If you like a
        product, write "I want to buy it". Kadai is an AI and can make mistakes. The product cards, the orders and the
        texts from our help pages are always right.
      </p>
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
      {usage?.assistantOn === false ? (
        <p className="notice">
          Ask Kadai is switched off at the moment. You can still <Link to="/search">search the products</Link> or <AskTeamLink>ask our team</AskTeamLink>.
        </p>
      ) : (
        <>
          <AssistantError error={ask.error ?? newChat.error} />
          <QuestionForm onSubmit={send} onStop={chat.current?.stop} isLocked={newChat.isPending} />
        </>
      )}
      {usage && <Usage usage={usage} />}
    </>
  );
}

/** onStop is undefined if Kadai is not working. isLocked: the customer has to wait until the new chat is ready. */
function QuestionForm({ onSubmit, onStop, isLocked }) {
  const input = useRef(null);
  const [voiceError, setVoiceError] = useState(null);

  return (
    <form className="chat-form" onSubmit={onSubmit}>
      <label htmlFor="question">Your message</label>
      <div className="search-box">
        <input ref={input} id="question" name="text" maxLength={500} required autoComplete="off"
          readOnly={Boolean(onStop) || isLocked} />
        {onStop ? (
          <Button type="button" onClick={onStop}>
            Stop
          </Button>
        ) : (
          <Button disabled={isLocked}>
            Send <Icon name="arrow" />
          </Button>
        )}
      </div>
      {SpeechRecognition && !onStop && (
        <>
          <p>
            <VoiceButton disabled={isLocked} onError={setVoiceError} onText={(text) => (input.current.value = text)} />
          </p>
          {voiceError && <p role="alert">{voiceError}</p>}
          <p className="quiet">
            If you click "Speak", your browser may send your voice to its maker (for example Google or Microsoft) to turn
            it into text. We get only the text.
          </p>
        </>
      )}
    </form>
  );
}

/** aria-busy: a screen reader waits for the complete answer, and does not start again with each sentence. */
function CurrentMessage({ question, text }) {
  return (
    <div aria-busy="true">
      <p className="chat-question">{question}</p>
      {text && <p className="chat-answer">{text}</p>}
      <p className="quiet">
        {text ? "Kadai is writing..." : "Looking at our shop and help pages. This can take up to a minute..."}
      </p>
    </div>
  );
}

function StoppedMessage({ question, text }) {
  return (
    <>
      <p className="chat-question">{question}</p>
      {text && <p className="chat-answer">{text}</p>}
      <p className="quiet">You stopped this answer.</p>
    </>
  );
}

/** React shows the text of the model as plain text, so HTML or links inside it can do nothing. */
function Message({ chatId, question, answer }) {
  const stock = new Map(answer.products.map((product) => [product.id, product.available]));
  return (
    <>
      <p className="chat-question">{question}</p>
      <p className="chat-answer">{answer.text}</p>
      {answer.products.length > 0 && <ProductGrid products={answer.products} stock={stock} />}
      {answer.reviews.length > 0 && <CustomerReviews reviews={answer.reviews} />}
      {answer.quoteId && <PreparedOrder quoteId={answer.quoteId} />}
      {answer.orders.length > 0 && <OrderList orders={answer.orders} />}
      {answer.sources.length > 0 && <Sources sources={answer.sources} />}
      <AnswerRating chatId={chatId} answer={answer} />
      <SupportOffer question={question} answer={answer} />
    </>
  );
}

/** Kadai is not sure, or the customer did not like the answer. Then a person can help. */
function SupportOffer({ question, answer }) {
  if (answer.isHelpful === false) {
    return (
      <p>
        A person can help you: <AskTeamLink text={question} kadaiAnswer={answer.text} />
      </p>
    );
  }
  // Not "if (answer.supportDraft)", because an empty draft is an offer too
  if (typeof answer.supportDraft === "string") {
    return (
      <p>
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
          <Link to={`/help/${documentId}`}>{section ? `${title}: ${section}` : title}</Link>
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
    <p className="quiet">
      <label>
        Used today: {usage.usedPercent}% <progress max="100" value={usage.usedPercent} />
      </label>{" "}
      Search and checkout always work.
    </p>
  );
}
