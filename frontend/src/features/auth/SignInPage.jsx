import { useMutation } from "@tanstack/react-query";
import { Link, Navigate, useLocation } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { Button } from "../../shop/Button.jsx";
import { AuthForm } from "./AuthForm.jsx";
import { useAuth } from "./AuthProvider.jsx";
import { DevLogins } from "./DevLogins.jsx";
import { PasswordField } from "./PasswordField.jsx";

export function SignInPage() {
  const { isSignedIn, signIn } = useAuth();
  const location = useLocation();
  const login = useMutation({ mutationFn: (form) => signIn(form.get("email"), form.get("password")) });

  if (isSignedIn) {
    return <Navigate to={location.state?.from ?? "/"} replace />;
  }

  function submit(event) {
    event.preventDefault();
    login.mutate(new FormData(event.target));
  }

  return (
    <>
      <AuthForm onSubmit={submit}>
        <title>Sign in | Kadai</title>
        <h1>Sign in</h1>
        <p>{location.state?.message ?? "Welcome back to Kadai."}</p>
        <Field label="Email" name="email" type="email" autoComplete="email" />
        <div className="password-row">
          <PasswordField name="password" autoComplete="current-password" />
          <Link to="/forgot-password">Forgot password?</Link>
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
