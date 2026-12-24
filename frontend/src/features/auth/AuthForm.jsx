import { Icon } from "../../shop/Icon.jsx";

/** The box of the pages for signing in, registering and passwords. "children" is the form. */
export function AuthForm({ onSubmit, children }) {
  return (
    <div className="auth">
      <aside className="auth-side" aria-label="Your account">
        <h2>Your Kadai account</h2>
        <ul>
          <li>
            <Icon name="box" /> See your orders and where they are
          </li>
          <li>
            <Icon name="heart" /> Keep products in your wishlist
          </li>
          <li>
            <Icon name="chat" /> Ask Kadai about products and orders
          </li>
        </ul>
      </aside>
      <form className="small-form" onSubmit={onSubmit}>
        {children}
      </form>
    </div>
  );
}
