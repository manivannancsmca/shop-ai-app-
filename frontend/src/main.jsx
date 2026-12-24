import "@fontsource-variable/bricolage-grotesque";
import "@fontsource-variable/hanken-grotesk";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { StrictMode } from "react";
import { createRoot } from "react-dom/client";
import { RouterProvider } from "react-router/dom";
import { router } from "./app/router.jsx";
import { AuthProvider } from "./features/auth/AuthProvider.jsx";
import "./styles.css";
import "./shop/styles/index.css";

// TanStack Query loads data from the server, remembers it, and loads it again when needed
const queryClient = new QueryClient({
  defaultOptions: {
    // Try once more if the server has a problem. An error like 404 will not change.
    queries: { retry: (count, error) => count < 1 && !(error.status < 500) },
  },
});

createRoot(document.getElementById("root")).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <RouterProvider router={router} />
      </AuthProvider>
    </QueryClientProvider>
  </StrictMode>,
);
