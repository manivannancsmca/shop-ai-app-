import { useQueryClient } from "@tanstack/react-query";
import { createContext, useContext, useEffect, useState } from "react";
import { refreshAccessToken, request, setAccessToken, setOnSessionEnd } from "../../shared/httpClient.js";

const AuthContext = createContext(null);

// Only a note that somebody was signed in here, so guests do not need a refresh call. It is no secret.
const SIGNED_IN_NOTE = "kadai-signed-in";

/** Every component can call useAuth() to see if the customer is signed in. */
export function useAuth() {
  return useContext(AuthContext);
}

export function AuthProvider({ children }) {
  const queryClient = useQueryClient();
  const [isReady, setIsReady] = useState(false);
  const [isSignedIn, setIsSignedIn] = useState(false);

  // After a page reload the access token is gone. Get a new one with the refresh cookie.
  useEffect(() => {
    setOnSessionEnd(() => {
      localStorage.removeItem(SIGNED_IN_NOTE);
      setIsSignedIn(false);
    });

    async function restoreLogin() {
      if (localStorage.getItem(SIGNED_IN_NOTE)) {
        // If the shop cannot be reached, continue as a guest. The next reload tries again.
        setIsSignedIn(await refreshAccessToken().catch(() => false));
      }
      setIsReady(true);
    }
    restoreLogin();
  }, []);

  async function signIn(email, password) {
    const { accessToken } = await request("POST", "/api/auth/login", { email, password });
    if (!readRoles(accessToken).includes("CUSTOMER")) {
      await request("POST", "/api/auth/logout");
      throw new Error("This is an admin account. Please use a customer account here.");
    }
    setAccessToken(accessToken);
    localStorage.setItem(SIGNED_IN_NOTE, "yes");
    // Move the guest cart to the customer. If this does not work, signing in is still fine.
    await request("POST", "/api/cart/merge").catch(() => {});
    setIsSignedIn(true);
    forgetPersonalData();
  }

  async function signOut() {
    await request("POST", "/api/auth/logout");
    setAccessToken(null);
    localStorage.removeItem(SIGNED_IN_NOTE);
    setIsSignedIn(false);
    forgetPersonalData();
  }

  /** The next person at this computer must not see the old orders. */
  function forgetPersonalData() {
    queryClient.removeQueries({ queryKey: ["orders"] });
    queryClient.removeQueries({ queryKey: ["notifications"] });
    queryClient.resetQueries({ queryKey: ["cart"] }); // the header shows the cart, so load it again
  }

  if (!isReady) {
    return null; // only a short moment
  }
  return <AuthContext value={{ isSignedIn, signIn, signOut }}>{children}</AuthContext>;
}

/** The middle part of the token is JSON. We only read it here. The server checks it. */
function readRoles(token) {
  const middle = token.split(".")[1].replaceAll("-", "+").replaceAll("_", "/");
  return JSON.parse(atob(middle)).roles;
}
