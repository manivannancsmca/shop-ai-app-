import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { Link, useLocation } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { Button } from "../../shop/Button.jsx";
import { AuthForm } from "./AuthForm.jsx";
import { useAuth } from "./AuthProvider.jsx";
import { BackToLastPage } from "./BackToLastPage.jsx";
import { DevLogins } from "./DevLogins.jsx";
import { PasswordField } from "./PasswordField.jsx";

export function SignInPage() {
  const { isSignedIn, signIn } = useAuth();
  const location = useLocation();
  const [email, setEmail] = useState(location.state?.email ?? ""); // the other pages take it along
  const login = useMutation({ mutationFn: (form) => signIn(form.get("email"), form.get("password")) });

  if (isSignedIn) {
    return <BackToLastPage />;
  }

  function submit(event) {
    event.preventDefault();
    login.mutate(new FormData(event.target));
  }

  return (
    <>
      <AuthForm title="Good food starts here" text="One account for your orders, your returns and your wishlist."
        onSubmit={submit}>
        <title>Sign in | Kadai</title>
        <h1>Sign in</h1>
        <p>{location.state?.message ?? "Welcome back to Kadai."}</p>
        <Field label="Email" name="email" type="email" autoComplete="email" value={email}
          onChange={(event) => setEmail(event.target.value)} />
        <div className="password-row">
          <PasswordField name="password" autoComplete="current-password" />
          <Link to="/forgot-password" state={{ ...location.state, email }}>
            Forgot password?
          </Link>
        </div>
        <ErrorMessage error={login.error} />
        <Button disabled={login.isPending}>{login.isPending ? "One moment..." : "Sign in"}</Button>
        <p className="auth-switch">
          New at Kadai?{" "}
          <Link to="/register" state={location.state}>
            Create an account
          </Link>
        </p>
      </AuthForm>
      {__DEV_LOGINS__ && <DevLogins />}
    </>
  );
}
