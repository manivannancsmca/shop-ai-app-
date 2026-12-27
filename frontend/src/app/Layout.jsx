import { useEffect } from "react";
import { Navigate, Outlet, ScrollRestoration, useLocation } from "react-router";
import { useAuth } from "../features/auth/AuthProvider.jsx";
import { LiveMessages } from "../features/live/LiveMessages.jsx";
import { countStep } from "../features/visits/visits.js";
import { LoadingBar } from "../shop/LoadingBar.jsx";
import { ScrollToTop } from "../shop/ScrollToTop.jsx";
import { Footer } from "./Footer.jsx";
import { Header } from "./Header.jsx";

/** The top and bottom of every page. <Outlet /> is the page itself. "shop" switches on the design of src/shop. */
export function Layout() {
  const { isAdmin, isSignedIn } = useAuth();
  const location = useLocation();

  useEffect(() => {
    if (!isAdmin) {
      countStep("VISIT");
    }
  }, [isAdmin]);

  // An admin cannot shop, so we always show the admin area
  if (isAdmin) {
    const from = location.state?.from ?? "";
    return <Navigate to={from.startsWith("/admin") ? from : "/admin"} replace />;
  }
  return (
    <div className="shop">
      <LoadingBar />
      <a className="skip-link" href="#content">
        Skip to content
      </a>
      <Header />
      {isSignedIn && <LiveMessages />}
      <main id="content" className="page" tabIndex={-1}>
        <Outlet />
      </main>
      <Footer />
      <ScrollToTop />
      <ScrollRestoration />
    </div>
  );
}
