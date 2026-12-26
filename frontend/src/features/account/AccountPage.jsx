import { useMutation } from "@tanstack/react-query";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { AccountDetails } from "./AccountDetails.jsx";
import { useAccount } from "./accountHooks.js";
import { DeleteAccount } from "./DeleteAccount.jsx";
import { EmailText } from "./EmailText.jsx";
import { Messages } from "./Messages.jsx";

const LINKS = [
  { to: "/orders", icon: "box", title: "Orders", text: "Track, pay or return" },
  { to: "/wishlist", icon: "heart", title: "Wishlist", text: "Products you saved" },
  { to: "/help", icon: "document", title: "Help", text: "Delivery, returns, payment" },
  { to: "/support", icon: "chat", title: "Ask our team", text: "Questions and answers" },
];

/** Three columns: who is signed in with the links to the other personal pages, the messages, and the details. */
export function AccountPage() {
  return (
    <>
      <title>Account | Kadai</title>
      <AccountHead />
      <div className="account-layout">
        <div className="card account-side">
          <Profile />
          <ul className="account-links">
            {LINKS.map(({ to, icon, title, text }) => (
              <li key={to}>
                <Link to={to}>
                  <Icon name={icon} />
                  <span>
                    {title} <small>{text}</small>
                  </span>
                </Link>
              </li>
            ))}
          </ul>
        </div>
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
  const logout = useMutation({ mutationFn: signOut });

  return (
    <>
      <div className="cart-head">
        <div>
          <h1>Your account</h1>
          <p className="quiet">Your messages and your details.</p>
        </div>
        <Button variant="white" size="small" icon="signOut" onClick={() => logout.mutate()} disabled={logout.isPending}>
          Sign out
        </Button>
      </div>
      <ErrorMessage error={logout.error} />
    </>
  );
}

function Profile() {
  const { data: account } = useAccount();
  return (
    <div className="account-profile">
      <span className="account-picture" aria-hidden="true">
        {account ? firstLetters(account.fullName) : <Icon name="user" />}
      </span>
      {account && (
        <p>
          <strong>{account.fullName}</strong> <span><EmailText email={account.email} /></span>
        </p>
      )}
    </div>
  );
}

/** "Priya Sharma" -> "PS" */
function firstLetters(fullName) {
  const words = fullName.trim().split(/\s+/);
  const chosen = words.length > 1 ? [words[0], words.at(-1)] : words;
  return chosen.map((word) => [...word][0]).join("").toUpperCase();
}
