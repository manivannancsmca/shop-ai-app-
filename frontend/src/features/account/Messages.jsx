import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Loading } from "../../shop/Loading.jsx";

const FIRST_MESSAGES = 5; // the others come after a click, so the page stays short

/** The messages from notification-service, the newest first. */
export function Messages() {
  const queryClient = useQueryClient();
  const [showAll, setShowAll] = useState(false);
  const [wantsNew, setWantsNew] = useState(false);
  const section = useRef(null);
  const clickedButton = useRef(null); // the place of the "Mark as read" button in the list, 0 is the first
  const { data, error } = useQuery({
    queryKey: ["notifications"],
    queryFn: () => request("GET", "/api/notifications?size=50"),
  });
  const markRead = useMutation({
    mutationFn: (id) => request("POST", `/api/notifications/${id}/read`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["notifications"] }),
  });
  const allMessages = data?.notifications ?? [];
  const newMessages = allMessages.filter((message) => !message.read);
  const onlyNew = wantsNew && newMessages.length > 0; // after the last new message, all messages come back
  const messages = onlyNew ? newMessages : allMessages;

  const readButtons = () => [...section.current.querySelectorAll(".link-button")];

  function mark(event, id) {
    clickedButton.current = readButtons().indexOf(event.currentTarget);
    markRead.mutate(id);
  }

  // The clicked button disappears. Without this, the keyboard would start again at the top of the page
  useEffect(() => {
    if (clickedButton.current === null || document.activeElement !== document.body) return;
    const buttons = readButtons();
    const next = buttons[clickedButton.current] ?? buttons.at(-1) ?? section.current.querySelector("h2");
    next.focus();
    clickedButton.current = null;
  }, [data]);

  return (
    <section ref={section} className="card messages">
      <div className="messages-head">
        <h2 tabIndex={-1}>Messages</h2>
        {data?.unread > 0 && <span className="badge badge-success">{data.unread} new</span>}
        {newMessages.length > 0 && (
          <div className="message-filter" role="group" aria-label="Which messages">
            <button type="button" aria-pressed={!onlyNew} onClick={() => setWantsNew(false)}>
              All
            </button>
            <button type="button" aria-pressed={onlyNew} onClick={() => setWantsNew(true)}>
              New
            </button>
          </div>
        )}
      </div>
      <ErrorMessage error={error ?? markRead.error} />
      {!data && !error && <Loading shape="lines" />}
      {data?.total === 0 && <EmptyState icon="bell" text="You have no messages yet." />}
      <ul className="message-list">
        {messages.slice(0, showAll ? undefined : FIRST_MESSAGES).map((message) => (
          <li key={message.id} className={message.read ? "" : "unread"}>
            <h3>
              {message.title} {!message.read && <span className="visually-hidden">(new)</span>}
            </h3>
            <p className="review-text">{message.text}</p>
            <div className="message-end">
              <p className="quiet">{formatDateTime(message.createdAt)}</p>
              {!message.read && (
                <button className="link-button" aria-label={`Mark as read: ${message.title}`}
                  onClick={(event) => mark(event, message.id)}>
                  Mark as read
                </button>
              )}
            </div>
          </li>
        ))}
      </ul>
      {messages.length > FIRST_MESSAGES && (
        <Button type="button" variant="white" size="small" aria-expanded={showAll} onClick={() => setShowAll(!showAll)}>
          {showAll ? "Show fewer messages" : `Show all ${messages.length} messages`}
        </Button>
      )}
    </section>
  );
}
