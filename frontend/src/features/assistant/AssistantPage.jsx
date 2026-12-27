import { useEffect, useRef, useState } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { LogoMark } from "../../shop/Logo.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { ProductGrid } from "../catalogue/ProductGrid.jsx";
import { OrderList } from "../orders/OrderParts.jsx";
import { PreparedOrder } from "../orders/PreparedOrder.jsx";
import { Stars } from "../reviews/Stars.jsx";
import { AskTeamLink } from "../support/AskTeamLink.jsx";
import { AnswerActions } from "./AnswerActions.jsx";
import { AnswerRating } from "./AnswerRating.jsx";
import { useAsk, useChat, useNewChat, useUsage } from "./assistantHooks.js";
import { ChatTurn } from "./ChatTurn.jsx";
import { ComparisonTable } from "./ComparisonTable.jsx";
import { QuestionForm, readQuestion } from "./QuestionForm.jsx";

/** For an empty chat. A click sends the question. */
const EXAMPLES = [
  { icon: "search", text: "What can I cook for a quick breakfast?" },
  { icon: "star", text: "What do customers say about your basmati rice?" },
  { icon: "box", text: "Where is my last order?", needsLogin: true },
  { icon: "cart", text: "Compare your teas", isForGuests: true },
  { icon: "return", text: "How can I return a product?" },
];

/** What Kadai knows. Only a text, and only on a big window. */
const TOPICS = [
  { icon: "cart", text: "Products and prices" },
  { icon: "star", text: "Reviews of customers" },
  { icon: "box", text: "Your orders", needsLogin: true },
  { icon: "truck", text: "Delivery and returns" },
  { icon: "card", text: "Payment" },
];

export function AssistantPage() {
  const { isSignedIn, isAdmin } = useAuth();
  const [wasSignedIn] = useState(isSignedIn);

  if (isAdmin) {
    return <Navigate to="/admin/ask" replace />; // admins have their own Kadai
  }
  if (wasSignedIn && !isSignedIn) {
    return <Navigate to="/sign-in" replace state={{ from: "/assistant" }} />; // the login ended while the page was open
  }
  return <OpenChat />;
}

function OpenChat() {
  const { data: chat } = useChat();
  return chat ? <Chat key={chat.id} chat={chat} /> : null;
}

function Chat({ chat }) {
  const ask = useAsk(chat.id);
  const newChat = useNewChat(chat.id);
  const { data: usage } = useUsage();
  const { isSignedIn } = useAuth();
  const draft = useLocation().state?.question; // a guest asked this, and then signed in
  const navigate = useNavigate();
  // From the chat and not from "ask", so it is still true when the customer opens a product and comes back
  const isWorking = chat.current !== undefined;
  const isSending = useRef(false);

  function send(text, onSuccess) {
    // The Enter key works even if there is no Send button.
    // And while "New chat" is working, a question would go to the old chat and disappear.
    if (isWorking || newChat.isPending) return;
    // isWorking changes only when React draws the page again. The Enter key can be faster, and would send it twice
    if (isSending.current) return;
    isSending.current = true;
    ask.mutate(text, { onSuccess, onSettled: () => (isSending.current = false) });
  }

  function submit(event) {
    event.preventDefault();
    const form = event.target;
    const text = readQuestion(form);
    if (text) {
      // After an error the text stays there, so the customer can send it again
      send(text, () => {
        form.elements.text.value = ""; // not form.reset(), it would bring the draft back
        if (draft) navigate("/assistant", { replace: true, state: null, preventScrollReset: true }); // forget the draft
      });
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
          {!isOff && <Topics isSignedIn={isSignedIn} />}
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
          {!isSignedIn && !isOff && (
            <p>
              You ask as a guest. <SignInLink>Sign in</SignInLink> to ask more, and to ask about your orders.
            </p>
          )}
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
            <QuestionForm draft={draft} onSubmit={submit} onStop={chat.current?.stop} isLocked={newChat.isPending} />
          </div>
        )}
        {hasWelcome && <Examples isSignedIn={isSignedIn} onAsk={send} isLocked={newChat.isPending} />}
      </div>
    </div>
  );
}

/** The customer comes back to the chat, and the question is in the field again. */
function SignInLink({ question, children }) {
  return (
    <Link to="/sign-in" state={{ from: "/assistant", fromState: { question } }}>
      {children}
    </Link>
  );
}

function Topics({ isSignedIn }) {
  return (
    <div className="chat-topics">
      <p>You can ask about</p>
      <ul>
        {TOPICS.filter(({ needsLogin }) => isSignedIn || !needsLogin).map(({ icon, text }) => (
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

function Examples({ isSignedIn, onAsk, isLocked }) {
  const examples = EXAMPLES.filter(({ needsLogin, isForGuests }) => (isSignedIn ? !isForGuests : !needsLogin));
  return (
    <ul className="chat-examples" aria-label="Examples">
      {examples.map(({ icon, text }) => (
        <li key={text}>
          <button type="button" disabled={isLocked} onClick={() => onAsk(text)}>
            <Icon name={icon} /> {text}
          </button>
        </li>
      ))}
    </ul>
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
      {text && <AnswerActions />}
    </ChatTurn>
  );
}

/** React shows the text of the model as plain text, so HTML or links inside it can do nothing. */
function Message({ chatId, question, answer }) {
  const stock = new Map(answer.products.map((product) => [product.id, product.available]));
  return (
    <ChatTurn question={question}>
      <p className="chat-answer">{answer.text}</p>
      {answer.comparison?.length > 0 ? (
        <ComparisonTable products={answer.products} rows={answer.comparison} stock={stock} />
      ) : (
        answer.products.length > 0 && <ProductGrid products={answer.products} stock={stock} />
      )}
      {answer.reviews.length > 0 && <CustomerReviews reviews={answer.reviews} />}
      {answer.quoteId && <PreparedOrder quoteId={answer.quoteId} />}
      {answer.orders.length > 0 && <OrderList orders={answer.orders} />}
      {answer.sources.length > 0 && <Sources sources={answer.sources} />}
      {answer.signInNeeded && (
        <p className="chat-offer">
          <SignInLink question={question}>Sign in</SignInLink> and ask this question again.
        </p>
      )}
      <AnswerActions>
        <AnswerRating chatId={chatId} answer={answer} />
      </AnswerActions>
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
        {error.code === "GUEST_ALLOWANCE_USED" && (
          <>
            <SignInLink>Sign in</SignInLink>,{" "}
          </>
        )}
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
