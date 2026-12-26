import { useLocation, useRouteError } from "react-router";
import { Button } from "../shop/Button.jsx";
import { Logo } from "../shop/Logo.jsx";
import { ErrorCard, SpilledBag } from "./ErrorCard.jsx";

// The first four links are shown, without the page that has the problem
const SHOP = {
  text: "This page did not load. It is our mistake, not yours. Try again, or go on shopping from here.",
  links: [
    { to: "/", icon: "home", title: "Start page", text: "Offers and new products" },
    { to: "/search", icon: "search", title: "All products", text: "Search and filter" },
    { to: "/cart", icon: "cart", title: "Your cart", text: "What you want to buy" },
    { to: "/help", icon: "question", title: "Help", text: "Delivery, returns, payment" },
    { to: "/orders", icon: "box", title: "Your orders", text: "Track, pay or return" },
  ],
};

const ADMIN = {
  text: "This page of the admin area did not load. Try again, or go on with your work from here.",
  links: [
    { to: "/admin", icon: "home", title: "Dashboard", text: "Today in numbers" },
    { to: "/admin/orders", icon: "cart", title: "Orders", text: "Send and cancel" },
    { to: "/admin/products", icon: "box", title: "Products", text: "Change and publish" },
    { to: "/admin/stock", icon: "shelf", title: "Stock", text: "What is left" },
    { to: "/admin/customers", icon: "people", title: "Customers", text: "Find and block" },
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
        <div className="bar">
          <Logo />
        </div>
      </header>
      <main className="error-main">
        {/* "a" and not <Link>: this loads everything again */}
        <ErrorCard title="Oops, something spilled" text={text} picture={<SpilledBag />}
          links={links.filter(({ to }) => to !== pathname)} as="a">
          <Button type="button" icon="repeat" onClick={() => window.location.reload()}>
            Try again
          </Button>
        </ErrorCard>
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
