import { useEffect, useRef, useState } from "react";
import { Navigate, Outlet, ScrollRestoration, useLocation } from "react-router";
import { NoAdminPage } from "../../app/NotFoundPage.jsx";
import { LoadingBar } from "../../shop/LoadingBar.jsx";
import { ScrollToTop } from "../../shop/ScrollToTop.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { AdminMenu, MenuToggle } from "./AdminMenu.jsx";
import { AdminTopBar } from "./AdminTopBar.jsx";

// This browser remembers that the admin wants only the icons of the menu
const MENU_CLOSED_NOTE = "kadai-admin-menu-closed";

/**
 * The menu on the left and the bar at the top. Only an admin can see the pages.
 * This check is only for the screen. The real protection is on the server: it checks the role in the token.
 */
export function AdminLayout() {
  const { isAdmin, isSignedIn } = useAuth();
  const location = useLocation();

  if (isSignedIn) {
    return <NoAdminPage />; // a customer
  }
  if (!isAdmin) {
    return <Navigate to="/sign-in" replace state={{ from: location.pathname + location.search }} />;
  }
  return <AdminArea />;
}

function AdminArea() {
  const area = useRef(null);
  const [isMenuOpen, setIsMenuOpen] = useState(() => !localStorage.getItem(MENU_CLOSED_NOTE));
  const location = useLocation();

  // A new page: close the open menu. "popover" is a part of HTML: the browser opens and closes it for us
  useEffect(() => {
    area.current.querySelector(":popover-open")?.hidePopover();
  }, [location]);

  function toggleMenu() {
    if (isMenuOpen) {
      localStorage.setItem(MENU_CLOSED_NOTE, "yes");
    } else {
      localStorage.removeItem(MENU_CLOSED_NOTE);
    }
    setIsMenuOpen(!isMenuOpen);
  }

  return (
    <div className={isMenuOpen ? "admin" : "admin menu-closed"} ref={area}>
      <LoadingBar />
      <a className="skip-link" href="#content">
        Skip to content
      </a>
      <MenuToggle isOpen={isMenuOpen} onToggle={toggleMenu} />
      <AdminMenu />
      <AdminTopBar />
      <main id="content" className="admin-content" tabIndex={-1}>
        <Outlet />
      </main>
      <ScrollToTop />
      <ScrollRestoration />
    </div>
  );
}
