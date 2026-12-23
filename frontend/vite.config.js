import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true, // the link in the "forgot password" email uses this port
    // The browser calls /api on this server, and this server sends the call to the API gateway
    proxy: { "/api": "http://127.0.0.1:8088" },
  },
});
