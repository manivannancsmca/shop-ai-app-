import { NavLink } from "react-router";
import { Icon } from "../../shop/Icon.jsx";

const GROUPS = [
  {
    title: "Sales",
    links: [
      { to: "/admin", text: "Dashboard", icon: "home" },
      { to: "/admin/alerts", text: "Alerts", icon: "alert" },
      { to: "/admin/failed-messages", text: "Failed messages", icon: "repeat" },
      { to: "/admin/orders", text: "Orders", icon: "cart" },
      { to: "/admin/returns", text: "Returns", icon: "return" },
      { to: "/admin/payments", text: "Payments", icon: "card" },
      { to: "/admin/reports", text: "Sales report", icon: "chart" },
    ],
  },
  {
    title: "Products",
    links: [
      { to: "/admin/products", text: "Products", icon: "box" },
      { to: "/admin/stock", text: "Stock", icon: "shelf" },
      { to: "/admin/coupons", text: "Coupons", icon: "coupon" },
    ],
  },
  {
    title: "Customers",
    links: [
      { to: "/admin/customers", text: "Customers", icon: "people" },
      { to: "/admin/support", text: "Questions", icon: "question" },
      { to: "/admin/reviews", text: "Reviews", icon: "star" },
      { to: "/admin/documents", text: "Help documents", icon: "document" },
      { to: "/admin/ai", text: "AI assistant", icon: "chat" },
      { to: "/admin/ai-safety", text: "AI safety", icon: "shield" },
    ],
  },
];

/** On a computer, MenuToggle slides it in and out. On a phone, the menu button in AdminTopBar opens it. */
export function AdminMenu() {
  return (
    <header id="admin-menu" className="admin-menu" popover="auto">
      <p className="logo">
        <svg viewBox="0 0 40 40" aria-hidden="true">
          <path d="M19 36C19 22 12 14 3 12c0 12 5 20 16 24z" fill="var(--primary)" />
          <path d="M21 36c0-16 5-26 16-30 1 15-4 26-16 30z" fill="var(--primary-bright)" />
          <circle cx="17" cy="8" r="4" fill="var(--accent)" />
        </svg>
        <span>
          Kadai
          <small>Admin</small>
        </span>
      </p>
      <nav aria-label="Admin">
        {GROUPS.map(({ title, links }) => (
          <div key={title}>
            <h2>{title}</h2>
            <ul>
              {links.map(({ to, text, icon }) => (
                <li key={to}>
                  {/* "end": /admin/orders must not mark the link to /admin */}
                  <NavLink to={to} end={to === "/admin"}>
                    <Icon name={icon} /> {text}
                  </NavLink>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </nav>
    </header>
  );
}

/** The round button on the right border of the menu. When the menu is closed, it stays at the left edge of the screen. */
export function MenuToggle({ isOpen, onToggle }) {
  return (
    <button className="menu-toggle" aria-label="Menu" aria-controls="admin-menu" aria-expanded={isOpen}
      title={isOpen ? "Close the menu" : "Open the menu"} onClick={onToggle}>
      <Icon name="down" />
    </button>
  );
}
