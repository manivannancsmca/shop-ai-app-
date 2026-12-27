import { useQueryClient } from "@tanstack/react-query";
import { createContext, useContext, useEffect, useState } from "react";
import { readRole, refreshAccessToken, request, setAccessToken, setOnSessionEnd } from "../../shared/httpClient.js";
import { clearRecentIds } from "../catalogue/recentProducts.js";

const AuthContext = createContext(null);

// Only a note that somebody was signed in here, so guests do not need a refresh call. It is no secret.
const SIGNED_IN_NOTE = "kadai-signed-in";

/** Every component can call useAuth() to see who is signed in. */
export function useAuth() {
  return useContext(AuthContext);
}

export function AuthProvider({ children }) {
  const queryClient = useQueryClient();
  const [isReady, setIsReady] = useState(false);
  const [role, setRole] = useState(null); // "CUSTOMER", "ADMIN", or null for a guest

  // After a page reload the access token is gone. Get a new one with the refresh cookie.
  useEffect(() => {
    setOnSessionEnd(() => {
      localStorage.removeItem(SIGNED_IN_NOTE);
      clearRecentIds();
      queryClient.removeQueries({ queryKey: ["assistant"] }); // a guest can open this page too, and must not see the old chat
      setRole(null);
    });

    // Somebody signed in or out in another tab. Load this tab again, so it shows the same person.
    function reloadWithOtherTab(event) {
      if (event.key === SIGNED_IN_NOTE) {
        window.location.reload();
      }
    }
    window.addEventListener("storage", reloadWithOtherTab);

    async function restoreLogin() {
      if (localStorage.getItem(SIGNED_IN_NOTE)) {
        // If the shop cannot be reached, continue as a guest. The next reload tries again.
        await refreshAccessToken().catch(() => {});
        setRole(readRole());
      }
      setIsReady(true);
    }
    restoreLogin();
    return () => window.removeEventListener("storage", reloadWithOtherTab);
  }, []);

  async function signIn(email, password) {
    const { accessToken } = await request("POST", "/api/auth/login", { email, password });
    setAccessToken(accessToken);
    localStorage.setItem(SIGNED_IN_NOTE, "yes");
    if (readRole() === "CUSTOMER") {
      // Move the guest cart to the customer. If this does not work, signing in is still fine.
      await request("POST", "/api/cart/merge").catch(() => {});
    }
    setRole(readRole());
    forgetPersonalData();
  }

  async function signOut() {
    await request("POST", "/api/auth/logout");
    forgetLogin();
  }

  /** All other logins of the customer end. This browser gets a new token, so it stays signed in. */
  async function changePassword(currentPassword, newPassword) {
    const { accessToken } = await request("POST", "/api/auth/change-password", { currentPassword, newPassword });
    setAccessToken(accessToken);
  }

  async function deleteAccount(password) {
    await request("POST", "/api/auth/delete-account", { password });
    forgetLogin();
  }

  function forgetLogin() {
    setAccessToken(null);
    localStorage.removeItem(SIGNED_IN_NOTE);
    clearRecentIds(); // the next person at this computer must not see what this customer looked at
    setRole(null);
    forgetPersonalData();
  }

  /** The next person at this computer must not see the old orders. */
  function forgetPersonalData() {
    queryClient.removeQueries({ queryKey: ["account"] });
    queryClient.removeQueries({ queryKey: ["orders"] });
    queryClient.removeQueries({ queryKey: ["notifications"] });
    queryClient.removeQueries({ queryKey: ["own-review"] });
    queryClient.removeQueries({ queryKey: ["wishlist"] });
    queryClient.removeQueries({ queryKey: ["support"] });
    queryClient.removeQueries({ queryKey: ["admin"] });
    queryClient.removeQueries({ queryKey: ["assistant"] });
    queryClient.resetQueries({ queryKey: ["cart"] }); // the header shows the cart, so load it again
  }

  if (!isReady) {
    return null; // only a short moment
  }
  // isSignedIn means: as a customer. An admin does not shop.
  const auth = {
    isSignedIn: role === "CUSTOMER", isAdmin: role === "ADMIN", signIn, signOut, changePassword, deleteAccount,
  };
  return <AuthContext value={auth}>{children}</AuthContext>;
}
