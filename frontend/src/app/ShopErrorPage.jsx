import { EmptyState } from "../shop/EmptyState.jsx";

/** Shown instead of a white page when a page of the shop has a bug. The admin area has its own: ErrorPage. */
export function ShopErrorPage() {
  return (
    <div className="shop">
      <main className="page">
        <h1>Something went wrong</h1>
        <EmptyState icon="alert" text="Please load the page again." />
        <p>
          {/* Not a <Link>: this loads everything again */}
          <a href="/">Go to the start page</a>
        </p>
      </main>
    </div>
  );
}
