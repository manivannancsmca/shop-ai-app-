import { Navigate, useLocation } from "react-router";

/** After the sign-in, the customer comes back to the page from before. See "from" in RequireLogin.jsx. */
export function BackToLastPage() {
  const { from = "/", fromState } = useLocation().state ?? {};
  // An admin was here before and signed out. A customer cannot open the admin area
  return <Navigate to={from.startsWith("/admin") ? "/" : from} replace state={fromState} />;
}
