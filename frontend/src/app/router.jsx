import { createBrowserRouter } from "react-router";
import { AccountPage } from "../features/account/AccountPage.jsx";
import { ForgotPasswordPage } from "../features/auth/ForgotPasswordPage.jsx";
import { RegisterPage } from "../features/auth/RegisterPage.jsx";
import { RequireLogin } from "../features/auth/RequireLogin.jsx";
import { ResetPasswordPage } from "../features/auth/ResetPasswordPage.jsx";
import { SignInPage } from "../features/auth/SignInPage.jsx";
import { CartPage } from "../features/cart/CartPage.jsx";
import { HomePage } from "../features/catalogue/HomePage.jsx";
import { ProductPage } from "../features/catalogue/ProductPage.jsx";
import { SearchPage } from "../features/catalogue/SearchPage.jsx";
import { OrderPage } from "../features/orders/OrderPage.jsx";
import { OrdersPage } from "../features/orders/OrdersPage.jsx";
import { ErrorPage } from "./ErrorPage.jsx";
import { Layout } from "./Layout.jsx";
import { NotFoundPage } from "./NotFoundPage.jsx";

/** Which address shows which page. */
export const router = createBrowserRouter([
  {
    element: <Layout />,
    errorElement: <ErrorPage />, // shown when a page has a bug
    children: [
      { path: "/", element: <HomePage /> },
      { path: "/search", element: <SearchPage /> },
      { path: "/products/:id", element: <ProductPage /> },
      { path: "/cart", element: <CartPage /> },
      {
        // These pages need a login
        element: <RequireLogin />,
        children: [
          { path: "/orders", element: <OrdersPage /> },
          { path: "/orders/:id", element: <OrderPage /> },
          { path: "/account", element: <AccountPage /> },
        ],
      },
      { path: "/sign-in", element: <SignInPage /> },
      { path: "/register", element: <RegisterPage /> },
      { path: "/forgot-password", element: <ForgotPasswordPage /> },
      { path: "/reset-password", element: <ResetPasswordPage /> },
      { path: "*", element: <NotFoundPage /> },
    ],
  },
]);
