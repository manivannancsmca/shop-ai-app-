import { useMutation } from "@tanstack/react-query";
import { Link, Navigate, useLocation } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { useAuth } from "./AuthProvider.jsx";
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
    <form className="small-form" onSubmit={submit}>
      <title>Sign in | Kadai</title>
      <h1>Sign in</h1>
      <p>{location.state?.message ?? "Welcome back."}</p>
      <Field label="Email" name="email" type="email" autoComplete="email" />
      <PasswordField name="password" autoComplete="current-password" />
      <ErrorMessage error={login.error} />
      <button className="button" disabled={login.isPending}>
        Sign in
      </button>
      <div className="form-links">
        <Link to="/register" state={location.state}>
          Create an account
        </Link>
        <Link to="/forgot-password">Forgot password?</Link>
      </div>
    </form>
  );
}
