import { Navigate, Outlet, useLocation } from "react-router";
import { useAuth } from "./AuthProvider.jsx";

/** Sends a guest to the sign-in page. After that, the customer comes back to this page. */
export function RequireLogin() {
  const { isSignedIn } = useAuth();
  const location = useLocation();
  return isSignedIn ? <Outlet /> : <Navigate to="/sign-in" replace state={{ from: location.pathname }} />;
}
