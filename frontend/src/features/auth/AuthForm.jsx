import { Icon } from "../../shop/Icon.jsx";

const REASONS = [
  { icon: "box", title: "Your orders", text: "See where they are" },
  { icon: "heart", title: "Your wishlist", text: "Keep the products you like" },
  { icon: "chat", title: "Ask Kadai", text: "Get answers about products and orders" },
];

/** The box of the pages for signing in, registering and passwords. "children" is the form. */
export function AuthForm({ onSubmit, children }) {
  return (
    <div className="auth">
      <aside className="auth-side" aria-label="Your account">
        <Leaves />
        <h2>Good food starts here</h2>
        <p>One Kadai account for all your shopping.</p>
        <ul>
          {REASONS.map(({ icon, title, text }) => (
            <li key={icon}>
              <Icon name={icon} />
              <div>
                <strong>{title}</strong>
                <p>{text}</p>
              </div>
            </li>
          ))}
        </ul>
      </aside>
      <form className="small-form" onSubmit={onSubmit}>
        {children}
      </form>
    </div>
  );
}

/** The leaves of our logo, big and pale. Only a decoration. */
function Leaves() {
  return (
    <svg className="auth-leaves" viewBox="0 0 40 40" aria-hidden="true">
      <path d="M19 36C19 22 12 14 3 12c0 12 5 20 16 24z" />
      <path d="M21 36c0-16 5-26 16-30 1 15-4 26-16 30z" />
      <circle cx="17" cy="8" r="4" />
    </svg>
  );
}
