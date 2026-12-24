import { Navigate, NavLink, Outlet, ScrollRestoration, useLocation } from "react-router";
import { NotFoundPage } from "../../app/NotFoundPage.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";

/**
 * The menu on the left. Only an admin can see the pages.
 * This check is only for the screen. The real protection is on the server: it checks the role in the token.
 */
export function AdminLayout() {
  const { isAdmin, isSignedIn, signOut } = useAuth();
  const location = useLocation();

  if (isSignedIn) {
    return <NotFoundPage />; // a customer
  }
  if (!isAdmin) {
    return <Navigate to="/sign-in" replace state={{ from: location.pathname }} />;
  }
  return (
    <div className="admin">
      <a className="skip-link" href="#content">
        Skip to content
      </a>
      <header className="admin-menu">
        <p className="logo">Kadai admin</p>
        <nav aria-label="Admin">
          <NavLink to="/admin" end>
            Overview
          </NavLink>
          <NavLink to="/admin/orders">Orders</NavLink>
          <NavLink to="/admin/returns">Returns</NavLink>
          <NavLink to="/admin/payments">Payments</NavLink>
          <NavLink to="/admin/customers">Customers</NavLink>
          <NavLink to="/admin/coupons">Coupons</NavLink>
          <NavLink to="/admin/products">Products</NavLink>
          <NavLink to="/admin/stock">Stock</NavLink>
          <NavLink to="/admin/reviews">Reviews</NavLink>
          <NavLink to="/admin/documents">Help documents</NavLink>
          <NavLink to="/admin/ai">AI assistant</NavLink>
        </nav>
        <button className="link-button" onClick={signOut}>
          Sign out
        </button>
      </header>
      <main id="content" className="admin-content" tabIndex={-1}>
        <Outlet />
      </main>
      <ScrollRestoration />
    </div>
  );
}
