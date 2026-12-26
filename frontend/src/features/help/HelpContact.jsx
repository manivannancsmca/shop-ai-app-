import { Link } from "react-router";
import { Icon } from "../../shop/Icon.jsx";

const LINKS = [
  { to: "/assistant", icon: "chat", title: "Ask Kadai", text: "Our AI answers at once" },
  { to: "/support", icon: "people", title: "Ask our team", text: "A person answers you" },
  { to: "/orders", icon: "box", title: "Your orders", text: "Track, cancel or return" },
];

/** For customers who did not find their answer. */
export function HelpContact() {
  return (
    <section className="card help-contact">
      <h2>Do you need more help?</h2>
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
    </section>
  );
}
