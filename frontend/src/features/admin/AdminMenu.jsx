import { useState } from "react";
import { NavLink } from "react-router";
import { Icon } from "../../shop/Icon.jsx";

const GROUPS = [
  {
    title: "Sales",
    links: [
      { to: "/admin", text: "Dashboard", icon: "home" },
      { to: "/admin/ask", text: "Ask Kadai", icon: "chat" },
      { to: "/admin/alerts", text: "Alerts", icon: "alert" },
      { to: "/admin/failed-messages", text: "Failed messages", icon: "repeat" },
      { to: "/admin/orders", text: "Orders", icon: "cart" },
      { to: "/admin/delivery", text: "Delivery times", icon: "truck" },
      { to: "/admin/returns", text: "Returns", icon: "return" },
      { to: "/admin/payments", text: "Payments", icon: "card" },
      { to: "/admin/reports", text: "Sales report", icon: "chart" },
    ],
  },
  {
    title: "Products",
    links: [
      { to: "/admin/products", text: "Products", icon: "box" },
      { to: "/admin/categories", text: "Categories", icon: "menu" },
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
      { to: "/admin/ai", text: "AI assistant", icon: "filter" },
      { to: "/admin/ai-safety", text: "AI safety", icon: "shield" },
    ],
  },
];

/**
 * On a computer, MenuToggle makes it small: then it shows only the icons, and the name of a page is in a small label
 * next to the mouse. On a phone, the menu button in AdminTopBar opens it.
 */
export function AdminMenu() {
  const [label, setLabel] = useState(null); // { text, top }

  function showLabel(event, text) {
    const { top, height } = event.currentTarget.getBoundingClientRect();
    setLabel({ text, top: top + height / 2 });
  }

  const hideLabel = () => setLabel(null);

  return (
    <>
      <header id="admin-menu" className="admin-menu" popover="auto" onScroll={hideLabel}
        onKeyDown={(event) => event.key === "Escape" && hideLabel()}>
        <p className="logo">
          <svg viewBox="0 0 40 40" aria-hidden="true">
            <path d="M19 36C19 22 12 14 3 12c0 12 5 20 16 24z" fill="var(--primary)" />
            <path d="M21 36c0-16 5-26 16-30 1 15-4 26-16 30z" fill="var(--primary-bright)" />
            <circle cx="17" cy="8" r="4" fill="var(--accent)" />
          </svg>
          <span className="menu-text">
            Kadai
            <small>Admin</small>
          </span>
        </p>
        <nav aria-label="Admin">
          {GROUPS.map(({ title, links }) => (
            <div key={title}>
              <h2>
                <span className="menu-text">{title}</span>
              </h2>
              <ul>
                {links.map(({ to, text, icon }) => (
                  <li key={to}>
                    {/* "end": /admin/orders must not mark the link to /admin */}
                    <NavLink to={to} end={to === "/admin"} onPointerEnter={(event) => showLabel(event, text)}
                      onPointerLeave={hideLabel} onFocus={(event) => showLabel(event, text)} onBlur={hideLabel}>
                      <Icon name={icon} /> <span className="menu-text">{text}</span>
                    </NavLink>
                  </li>
                ))}
              </ul>
            </div>
          ))}
        </nav>
      </header>
      {/* Not inside the menu, because the menu can scroll and would cut it off. A screen reader reads the link itself. */}
      {label && (
        <span key={label.text} className="menu-label" style={{ top: label.top }} aria-hidden="true">
          {label.text}
        </span>
      )}
    </>
  );
}

/** The round button on the right border of the menu. It makes the menu small or wide. */
export function MenuToggle({ isOpen, onToggle }) {
  return (
    <button className="menu-toggle" aria-label="Menu" aria-controls="admin-menu" aria-expanded={isOpen}
      title={isOpen ? "Show only the icons" : "Show the names"} onClick={onToggle}>
      <Icon name="down" />
    </button>
  );
}
