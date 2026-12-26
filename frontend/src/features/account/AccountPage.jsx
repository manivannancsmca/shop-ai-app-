import { useMutation } from "@tanstack/react-query";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { AccountDetails } from "./AccountDetails.jsx";
import { useAccount } from "./accountHooks.js";
import { DeleteAccount } from "./DeleteAccount.jsx";
import { Messages } from "./Messages.jsx";

const LINKS = [
  { to: "/orders", icon: "box", title: "Orders", text: "Track, pay or return" },
  { to: "/wishlist", icon: "heart", title: "Wishlist", text: "Products you saved" },
  { to: "/help", icon: "document", title: "Help", text: "Delivery, returns, payment" },
  { to: "/support", icon: "chat", title: "Ask our team", text: "Questions and answers" },
];

/** Who is signed in, the links to the other personal pages, the messages, and the details of the customer. */
export function AccountPage() {
  return (
    <>
      <title>Account | Kadai</title>
      <AccountHead />
      <ul className="account-links">
        {LINKS.map(({ to, icon, title, text }) => (
          <li key={to}>
            <Link className="card" to={to}>
              <Icon name={icon} />
              <span>
                {title} <small>{text}</small>
              </span>
            </Link>
          </li>
        ))}
      </ul>
      <div className="account-layout">
        <Messages />
        <div>
          <AccountDetails />
          <DeleteAccount />
        </div>
      </div>
    </>
  );
}

function AccountHead() {
  const { signOut } = useAuth();
  const { data: account } = useAccount();
  const logout = useMutation({ mutationFn: signOut });

  return (
    <>
      <div className="account-head">
        <span className="account-picture" aria-hidden="true">
          {account ? firstLetters(account.fullName) : <Icon name="user" />}
        </span>
        <div className="account-name">
          <h1>Your account</h1>
          {account && (
            <p>
              <strong>{account.fullName}</strong> <span>{account.email}</span>
            </p>
          )}
        </div>
        <Button variant="white" icon="signOut" onClick={() => logout.mutate()} disabled={logout.isPending}>
          Sign out
        </Button>
      </div>
      <ErrorMessage error={logout.error} />
    </>
  );
}

/** "Priya Sharma" -> "PS" */
function firstLetters(fullName) {
  const words = fullName.trim().split(/\s+/);
  const chosen = words.length > 1 ? [words[0], words.at(-1)] : words;
  return chosen.map((word) => [...word][0]).join("").toUpperCase();
}
