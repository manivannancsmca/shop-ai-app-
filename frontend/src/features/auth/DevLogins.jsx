import { useMutation } from "@tanstack/react-query";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { useAuth } from "./AuthProvider.jsx";

/**
 * Sign in with one click. Only for development: vite.config.js fills __DEV_LOGINS__ from infra\.env,
 * and a build does not contain this file. The styles are here, so a build does not contain them either.
 */
export function DevLogins() {
  const { signIn } = useAuth();
  const login = useMutation({
    mutationFn: async ({ email, password, canRegister }) => {
      try {
        await signIn(email, password);
      } catch (error) {
        if (error.status !== 401 || !canRegister) {
          throw error;
        }
        // The test customer does not exist yet, for example in a new database
        await request("POST", "/api/auth/register", { fullName: "Test Customer", email, password });
        await signIn(email, password);
      }
    },
  });

  return (
    <div className="card" style={{ maxWidth: "56rem", margin: "0 auto var(--space-5)" }}>
      <h2>Development logins</h2>
      <p className="quiet">Sign in with one click. This box is not in the demo or production website.</p>
      <div style={{ display: "flex", flexWrap: "wrap", gap: "var(--space-3)" }}>
        {__DEV_LOGINS__.map((account) => (
          <Button key={account.role} type="button" variant="white" disabled={login.isPending}
            onClick={() => login.mutate(account)}>
            {account.role}: {account.email}
          </Button>
        ))}
      </div>
      <ErrorMessage error={login.error} />
    </div>
  );
}
