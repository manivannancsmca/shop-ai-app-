import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { request } from "../../shared/httpClient.js";
import { useAuth } from "../auth/AuthProvider.jsx";

/** The messages from notification-service, and the sign-out button. */
export function AccountPage() {
  const { signOut } = useAuth();
  const queryClient = useQueryClient();
  const logout = useMutation({ mutationFn: signOut });
  const { data, error } = useQuery({
    queryKey: ["notifications"],
    queryFn: () => request("GET", "/api/notifications?size=50"),
  });
  const markRead = useMutation({
    mutationFn: (id) => request("POST", `/api/notifications/${id}/read`),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["notifications"] }),
  });

  return (
    <>
      <title>Account | Kadai</title>
      <div className="section-title">
        <h1>Account</h1>
        <button className="button button-white" onClick={() => logout.mutate()} disabled={logout.isPending}>
          Sign out
        </button>
      </div>
      <ErrorMessage error={error ?? logout.error ?? markRead.error} />
      <h2>Messages {data && `(${data.unread} new)`}</h2>
      {data?.total === 0 && <p>You have no messages yet.</p>}
      <ul className="message-list">
        {data?.notifications.map((message) => (
          <li key={message.id} className={message.read ? "" : "unread"}>
            <h3>{message.title}</h3>
            <p>{message.text}</p>
            <p className="quiet">{formatDateTime(message.createdAt)}</p>
            {!message.read && (
              <button className="link-button" aria-label={`Mark as read: ${message.title}`} onClick={() => markRead.mutate(message.id)}>
                Mark as read
              </button>
            )}
          </li>
        ))}
      </ul>
    </>
  );
}
