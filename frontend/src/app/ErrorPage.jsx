import { useLocation, useRouteError } from "react-router";
import { Small } from "../shared/productDrawings.jsx";
import { Button } from "../shop/Button.jsx";
import { Icon } from "../shop/Icon.jsx";
import { Logo } from "../shop/Logo.jsx";

const SHOP = {
  text: "This page did not load. It is our mistake, not yours. Try again, or go on shopping from here.",
  links: [
    { to: "/", text: "Start page", icon: "home" },
    { to: "/search", text: "All products", icon: "box" },
    { to: "/cart", text: "Your cart", icon: "cart" },
    { to: "/help", text: "Help", icon: "question" },
  ],
};

const ADMIN = {
  text: "This page of the admin area did not load. Try again, or go on with your work from here.",
  links: [
    { to: "/admin", text: "Dashboard", icon: "home" },
    { to: "/admin/orders", text: "Orders", icon: "cart" },
    { to: "/admin/products", text: "Products", icon: "box" },
    { to: "/admin/stock", text: "Stock", icon: "shelf" },
    { to: "/admin/customers", text: "Customers", icon: "people" },
  ],
};

/**
 * Shown instead of a white page when a page has a bug, or when its file cannot be loaded.
 * It always uses the design of the shop: admin.css is maybe the file that is missing.
 */
export function ErrorPage({ isAdminArea = false }) {
  const error = useRouteError();
  const { pathname } = useLocation();
  const { text, links } = isAdminArea ? ADMIN : SHOP;

  return (
    <div className="shop error-page">
      <title>Something went wrong | Kadai</title>
      <header className="error-head">
        <Logo />
      </header>
      <main className="error-main">
        <div className="error-card">
          <div role="alert">
            <h1>Oops, something spilled</h1>
            <p className="quiet">{text}</p>
          </div>
          <Button type="button" icon="repeat" onClick={() => window.location.reload()}>
            Try again
          </Button>
          <SpilledBag />
        </div>
        <nav aria-label="Other pages">
          <ul className="error-links">
            {links.filter(({ to }) => to !== pathname).map(({ to, text, icon }) => (
              <li key={to}>
                {/* Not a <Link>: this loads everything again */}
                <a href={to}>
                  <Icon name={icon} /> {text}
                </a>
              </li>
            ))}
          </ul>
        </nav>
        {/* Only for "npm run dev". A customer must not see it */}
        {import.meta.env.DEV && error && (
          <details className="error-details">
            <summary>Details for developers</summary>
            <pre tabIndex={0}>{error.stack ?? error.statusText ?? String(error)}</pre>
          </details>
        )}
      </main>
    </div>
  );
}

/** The bag of the start page, but it fell over. */
function SpilledBag() {
  return (
    <svg className="error-picture" viewBox="0 0 400 220" aria-hidden="true">
      <ellipse cx="200" cy="198" rx="180" ry="12" fill="var(--primary-dark)" opacity="0.12" />
      <path d="M34 80 L184 68 V198 H34 z" fill="#d9ad77" />
      <path d="M34 172 H184 V198 H34 z" fill="#c49560" />
      <ellipse cx="184" cy="133" rx="20" ry="65" fill="#8f6636" />
      <text x="90" y="142" fill="#14602a" fontSize="28" fontWeight="800" textAnchor="middle" transform="rotate(-4 90 142)">
        Kadai
      </text>
      <Small name="broccoli" x={196} y={120} size={0.8} />
      <Small name="tomato" x={246} y={156} size={0.6} />
      <Small name="orange" x={294} y={150} size={0.65} />
      <Small name="apple" x={344} y={156} size={0.55} />
    </svg>
  );
}
