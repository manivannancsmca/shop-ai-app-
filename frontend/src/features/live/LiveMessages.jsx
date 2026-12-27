import { useQueryClient } from "@tanstack/react-query";
import { useEffect, useEffectEvent, useRef, useState } from "react";
import { Link, useLocation } from "react-router";
import { watchEvents } from "../../shared/httpClient.js";
import { Icon } from "../../shop/Icon.jsx";
import { connectThisTab } from "./liveConnection.js";

const CHANGED = ["orders", "returns", "notifications", "support"]; // a message can be about each of them
const MOST_MESSAGES = 3; // at the same time
const SHOW_FOR = 10_000; // milliseconds. Later, the message is still on the page "Account"

/**
 * Shows new messages of the shop at once, for example "Your order KD-12 is packed", and loads the changed data again.
 * Only for a customer who is signed in.
 */
export function LiveMessages() {
  const queryClient = useQueryClient();
  const { pathname } = useLocation();
  const [messages, setMessages] = useState([]);
  const nextId = useRef(1);
  const wasConnected = useRef(false);

  function loadAgain() {
    CHANGED.forEach((name) => queryClient.invalidateQueries({ queryKey: [name] }));
  }

  const handleEvent = useEffectEvent((name, data) => {
    if (name === "ready") {
      // The first time, the page has just loaded everything. After a break, something can be missing
      if (wasConnected.current) loadAgain();
      wasConnected.current = true;
    } else if (name === "message") {
      loadAgain();
      // The page of this order shows the new status itself
      if (pathname !== `/orders/${data.orderId}`) {
        const message = { ...data, id: nextId.current++ };
        setMessages((old) => [...old, message].slice(-MOST_MESSAGES));
      }
    }
  });

  useEffect(
    () =>
      connectThisTab(
        (onEvent, signal) => watchEvents("/api/notifications/stream", onEvent, signal),
        (name, data) => handleEvent(name, data),
      ),
    [],
  );

  return (
    // role="status": a screen reader says the new message. The box must be there before the first one
    <div className="live-messages" role="status">
      {messages.map((message) => (
        <LiveMessage key={message.id} message={message}
          onClose={() => setMessages((old) => old.filter(({ id }) => id !== message.id))} />
      ))}
    </div>
  );
}

function LiveMessage({ message, onClose }) {
  const [isUsed, setIsUsed] = useState(false); // the mouse or the keyboard is on it, so the customer still reads
  const close = useEffectEvent(onClose);

  useEffect(() => {
    if (isUsed) return undefined;
    let timer;
    function startTimer() {
      clearTimeout(timer);
      if (!document.hidden) timer = setTimeout(() => close(), SHOW_FOR); // wait until the customer looks at this tab
    }
    startTimer();
    document.addEventListener("visibilitychange", startTimer);
    return () => {
      clearTimeout(timer);
      document.removeEventListener("visibilitychange", startTimer);
    };
  }, [isUsed]);

  function closeNow() {
    onClose();
    // The button disappears, so the keyboard continues at the start of the page
    document.getElementById("content").focus({ preventScroll: true });
  }

  return (
    <div className="live-message" onMouseEnter={() => setIsUsed(true)} onMouseLeave={() => setIsUsed(false)}
      onFocus={() => setIsUsed(true)} onBlur={() => setIsUsed(false)}>
      <Icon name={message.orderId ? "box" : "bell"} />
      <div>
        <strong>{message.title}</strong>
        <p>{message.text}</p>
        <Link to={message.orderId ? `/orders/${message.orderId}` : "/account"} onClick={onClose}>
          {message.orderId ? "See the order" : "See all messages"}
        </Link>
      </div>
      <button type="button" aria-label="Close message" onClick={closeNow}>
        <Icon name="close" />
      </button>
    </div>
  );
}
