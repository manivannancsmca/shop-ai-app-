import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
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
  const { data, error } = useQuery({
    queryKey: ["notifications"],
    queryFn: () => request("GET", "/api/notifications?size=50"),
  });
  const markRead = useMutation({
    mutationFn: (id) => request("POST", `/api/notifications/${id}/read`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["notifications"] }),
  });
  const messages = data?.notifications ?? [];

  return (
    <section className="card">
      <div className="messages-head">
        <h2>Messages</h2>
        {data?.unread > 0 && <span className="badge badge-success">{data.unread} new</span>}
      </div>
      <ErrorMessage error={error ?? markRead.error} />
      {!data && !error && <Loading />}
      {data?.total === 0 && <EmptyState icon="bell" text="You have no messages yet." />}
      <ul className="message-list">
        {messages.slice(0, showAll ? undefined : FIRST_MESSAGES).map((message) => (
          <li key={message.id} className={message.read ? "" : "unread"}>
            <h3>{message.title}</h3>
            <p className="review-text">{message.text}</p>
            <div className="message-end">
              <p className="quiet">{formatDateTime(message.createdAt)}</p>
              {!message.read && (
                <button className="link-button" aria-label={`Mark as read: ${message.title}`} onClick={() => markRead.mutate(message.id)}>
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
