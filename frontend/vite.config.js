import react from "@vitejs/plugin-react";
import { fileURLToPath } from "node:url";
import { defineConfig, loadEnv } from "vite";

export default defineConfig(({ command, mode }) => ({
  plugins: [react()],
  define: {
    // Only for "npm run dev". In every build, and with another mode (--mode demo), this is null:
    // then the box with the test logins and the passwords are not in the website at all.
    __DEV_LOGINS__: JSON.stringify(command === "serve" && mode === "development" ? readDevLogins(mode) : null),
  },
  server: {
    port: 5173,
    strictPort: true, // the link in the "forgot password" email uses this port
    // The browser calls /api on this server, and this server sends the call to the API gateway
    proxy: { "/api": "http://127.0.0.1:8088" },
  },
}));

/** The test logins from infra\.env. A login without an email or a password is left out. */
function readDevLogins(mode) {
  const infraFolder = fileURLToPath(new URL("../infra", import.meta.url));
  const env = loadEnv(mode, infraFolder, ["ADMIN_", "DEV_CUSTOMER_"]);
  return [
    { role: "Customer", email: env.DEV_CUSTOMER_EMAIL, password: env.DEV_CUSTOMER_PASSWORD, canRegister: true },
    { role: "Admin", email: env.ADMIN_EMAIL, password: env.ADMIN_PASSWORD },
  ].filter((login) => login.email && login.password);
}
