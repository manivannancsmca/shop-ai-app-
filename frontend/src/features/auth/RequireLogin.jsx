import { Navigate, Outlet, useLocation } from "react-router";
import { useAuth } from "./AuthProvider.jsx";

/** Sends a guest to the sign-in page. After that, the customer comes back to this page, with the same "state". */
export function RequireLogin() {
  const { isSignedIn } = useAuth();
  const location = useLocation();
  // "search" is the part after the "?", for example the token of a link in an email
  const from = location.pathname + location.search;
  return isSignedIn ? <Outlet /> : <Navigate to="/sign-in" replace state={{ from, fromState: location.state }} />;
}
