import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { AccountDetails } from "./AccountDetails.jsx";
import { DeleteAccount } from "./DeleteAccount.jsx";

const LINKS = [
  { to: "/orders", icon: "box", text: "Orders" },
  { to: "/wishlist", icon: "heart", text: "Wishlist" },
  { to: "/help", icon: "document", text: "Help" },
  { to: "/support", icon: "chat", text: "Ask our team" },
];

/** The messages from notification-service, the details of the customer, and the sign-out button. */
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
        <Button variant="white" onClick={() => logout.mutate()} disabled={logout.isPending}>
          Sign out
        </Button>
      </div>
      <ErrorMessage error={error ?? logout.error ?? markRead.error} />
      <ul className="account-links">
        {LINKS.map(({ to, icon, text }) => (
          <li key={to}>
            <Link className="card" to={to}>
              <Icon name={icon} /> {text}
            </Link>
          </li>
        ))}
      </ul>
      <h2>Messages {data && `(${data.unread} new)`}</h2>
      {data?.total === 0 && <p>You have no messages yet.</p>}
      <ul className="message-list">
        {data?.notifications.map((message) => (
          <li key={message.id} className={message.read ? "" : "unread"}>
            <h3>{message.title}</h3>
            <p className="review-text">{message.text}</p>
            <p className="quiet">{formatDateTime(message.createdAt)}</p>
            {!message.read && (
              <button className="link-button" aria-label={`Mark as read: ${message.title}`} onClick={() => markRead.mutate(message.id)}>
                Mark as read
              </button>
            )}
          </li>
        ))}
      </ul>
      <AccountDetails />
      <DeleteAccount />
    </>
  );
}
