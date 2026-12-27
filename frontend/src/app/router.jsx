import { createBrowserRouter } from "react-router";
import { AccountPage } from "../features/account/AccountPage.jsx";
import { ConfirmEmailPage } from "../features/account/ConfirmEmailPage.jsx";
import { ForgotPasswordPage } from "../features/auth/ForgotPasswordPage.jsx";
import { RegisterPage } from "../features/auth/RegisterPage.jsx";
import { RequireLogin } from "../features/auth/RequireLogin.jsx";
import { ResetPasswordPage } from "../features/auth/ResetPasswordPage.jsx";
import { SignInPage } from "../features/auth/SignInPage.jsx";
import { CartPage } from "../features/cart/CartPage.jsx";
import { CategoriesPage } from "../features/catalogue/CategoriesPage.jsx";
import { HomePage } from "../features/catalogue/HomePage.jsx";
import { ProductPage } from "../features/catalogue/ProductPage.jsx";
import { SearchPage } from "../features/catalogue/SearchPage.jsx";
import { HelpDocumentPage } from "../features/help/HelpDocumentPage.jsx";
import { HelpPage } from "../features/help/HelpPage.jsx";
import { BillPage } from "../features/orders/BillPage.jsx";
import { OrderPage } from "../features/orders/OrderPage.jsx";
import { OrdersPage } from "../features/orders/OrdersPage.jsx";
import { ReturnLabelPage } from "../features/orders/ReturnLabelPage.jsx";
import { SupportPage } from "../features/support/SupportPage.jsx";
import { WishlistPage } from "../features/wishlist/WishlistPage.jsx";
import { ErrorPage } from "./ErrorPage.jsx";
import { Layout } from "./Layout.jsx";
import { AdminNotFoundPage, NotFoundPage } from "./NotFoundPage.jsx";

// The admin code is a separate file. The browser loads it only when somebody opens an admin page.
function adminPage(name) {
  return async () => {
    const pages = await import("../features/admin/index.js");
    return { Component: pages[name] };
  };
}

async function assistantPage() {
  const { AssistantPage } = await import("../features/assistant/AssistantPage.jsx");
  return { Component: AssistantPage };
}

/** Which address shows which page. */
export const router = createBrowserRouter([
  {
    element: <Layout />,
    errorElement: <ErrorPage />, // shown when a page has a bug
    hydrateFallbackElement: <></>, // nothing: index.html shows the leaves until the first page is here
    children: [
      { path: "/", element: <HomePage /> },
      { path: "/search", element: <SearchPage /> },
      { path: "/categories", element: <CategoriesPage /> },
      { path: "/products/:id", element: <ProductPage /> },
      { path: "/cart", element: <CartPage /> },
      { path: "/help", element: <HelpPage /> },
      { path: "/help/:id", element: <HelpDocumentPage /> },
      {
        // These pages need a login
        element: <RequireLogin />,
        children: [
          { path: "/orders", element: <OrdersPage /> },
          { path: "/orders/:id", element: <OrderPage /> },
          { path: "/orders/:id/bill", element: <BillPage /> },
          { path: "/orders/:id/returns/:returnId/label", element: <ReturnLabelPage /> },
          { path: "/wishlist", element: <WishlistPage /> },
          { path: "/support", element: <SupportPage /> },
          { path: "/account", element: <AccountPage /> },
          { path: "/confirm-email", element: <ConfirmEmailPage /> },
          { path: "/assistant", lazy: assistantPage },
        ],
      },
      { path: "/sign-in", element: <SignInPage /> },
      { path: "/register", element: <RegisterPage /> },
      { path: "/forgot-password", element: <ForgotPasswordPage /> },
      { path: "/reset-password", element: <ResetPasswordPage /> },
      { path: "*", element: <NotFoundPage /> },
    ],
  },
  {
    path: "/admin",
    lazy: adminPage("AdminLayout"), // also checks that an admin is signed in
    errorElement: <ErrorPage isAdminArea />,
    hydrateFallbackElement: <></>, // nothing: index.html shows the leaves until the first page is here
    children: [
      { index: true, lazy: adminPage("DashboardPage") },
      { path: "ask", lazy: adminPage("AskPage") },
      { path: "alerts", lazy: adminPage("AdminAlertsPage") },
      { path: "failed-messages", lazy: adminPage("AdminFailedMessagesPage") },
      {
        path: "orders",
        lazy: adminPage("AdminOrdersPage"),
        children: [{ path: ":id", lazy: adminPage("AdminOrderPage") }], // a panel over the list
      },
      { path: "orders/:id/packing-list", lazy: adminPage("PackingListPage") },
      { path: "delivery", lazy: adminPage("AdminDeliveryPage") },
      { path: "returns", lazy: adminPage("AdminReturnsPage") },
      { path: "returns/report", lazy: adminPage("AdminReturnReportPage") },
      { path: "payments", lazy: adminPage("AdminPaymentsPage") },
      {
        path: "customers",
        lazy: adminPage("AdminCustomersPage"),
        children: [{ path: ":id", lazy: adminPage("CustomerPanel") }], // a panel over the list
      },
      { path: "coupons", lazy: adminPage("AdminCouponsPage") },
      {
        path: "products",
        lazy: adminPage("AdminProductsPage"),
        children: [{ path: ":id", lazy: adminPage("ProductPanel") }], // also "new": a panel over the list
      },
      { path: "categories", lazy: adminPage("AdminCategoriesPage") },
      { path: "reports", lazy: adminPage("AdminReportPage") },
      { path: "search", lazy: adminPage("AdminSearchPage") },
      { path: "stock", lazy: adminPage("AdminStockPage") },
      { path: "reviews", lazy: adminPage("AdminReviewsPage") },
      { path: "ai", lazy: adminPage("AdminAiPage") },
      { path: "ai-safety", lazy: adminPage("FlaggedAnswersPage") },
      { path: "ai-safety/blocks", lazy: adminPage("BlocksPage") },
      { path: "ai-safety/random", lazy: adminPage("PickedAnswersPage") },
      { path: "ai-safety/tools", lazy: adminPage("ToolCallsPage") },
      { path: "ai-safety/tests", lazy: adminPage("TestRunsPage") },
      { path: "ai-safety/tests/:id", lazy: adminPage("TestRunPage") },
      { path: "support", lazy: adminPage("AdminSupportPage") },
      {
        path: "documents",
        lazy: adminPage("AdminDocumentsPage"),
        children: [{ path: ":id", lazy: adminPage("DocumentPanel") }], // also "new": a panel over the list
      },
      { path: "*", element: <AdminNotFoundPage /> },
    ],
  },
]);
