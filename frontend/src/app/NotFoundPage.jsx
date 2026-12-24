import { EmptyState } from "../shop/EmptyState.jsx";

/** The admin area shows this page to a customer, without our Layout. So it needs its own "shop". */
export function NotFoundPage() {
  return (
    <div className="shop not-found">
      <title>Not found | Kadai</title>
      <h1>We cannot find this page</h1>
      <EmptyState icon="search" text="Maybe the address is wrong, or the page is gone." to="/" linkText="Go to the start page" />
    </div>
  );
}
