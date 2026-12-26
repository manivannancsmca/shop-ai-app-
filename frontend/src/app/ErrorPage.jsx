import { useLocation, useRouteError } from "react-router";
import { Button } from "../shop/Button.jsx";
import { ErrorCard, ErrorHead, SpilledBag } from "./ErrorCard.jsx";
import { ADMIN_LINKS, SHOP_LINKS } from "./errorLinks.js";

const SHOP_TEXT = "This page did not load. It is our mistake, not yours. Try again, or go on shopping from here.";
const ADMIN_TEXT = "This page of the admin area did not load. Try again, or go on with your work from here.";

/**
 * Shown instead of a white page when a page has a bug, or when its file cannot be loaded.
 * It always uses the design of the shop: admin.css is maybe the file that is missing.
 */
export function ErrorPage({ isAdminArea = false }) {
  const error = useRouteError();
  const { pathname } = useLocation();
  const links = isAdminArea ? ADMIN_LINKS : SHOP_LINKS;

  return (
    <div className="shop error-page">
      <title>Something went wrong | Kadai</title>
      <ErrorHead />
      <main className="error-main">
        {/* "a" and not <Link>: this loads everything again */}
        <ErrorCard title="Oops, something spilled" text={isAdminArea ? ADMIN_TEXT : SHOP_TEXT}
          picture={<SpilledBag />} links={links.filter(({ to }) => to !== pathname)} as="a">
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
