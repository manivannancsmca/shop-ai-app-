import { useMutation } from "@tanstack/react-query";
import { Link, Navigate, useLocation } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { AuthForm } from "./AuthForm.jsx";
import { useAuth } from "./AuthProvider.jsx";
import { PasswordField } from "./PasswordField.jsx";

export function RegisterPage() {
  const { isSignedIn, signIn } = useAuth();
  const location = useLocation();

  const register = useMutation({
    mutationFn: async ({ fullName, email, password }) => {
      await request("POST", "/api/auth/register", { fullName, email, password });
      await signIn(email, password);
    },
  });

  if (isSignedIn) {
    return <Navigate to={location.state?.from ?? "/"} replace />;
  }

  function submit(event) {
    event.preventDefault();
    register.mutate(Object.fromEntries(new FormData(event.target)));
  }

  const fieldErrors = register.error?.fieldErrors ?? {};
  return (
    <AuthForm onSubmit={submit}>
      <title>Create an account | Kadai</title>
      <h1>Create an account</h1>
      <Field label="Full name" name="fullName" autoComplete="name" maxLength={100} error={fieldErrors.fullName} />
      <Field label="Email" name="email" type="email" autoComplete="email" error={fieldErrors.email} />
      <PasswordField label="Password (10 characters or more)" name="password" autoComplete="new-password"
        minLength={10} maxLength={72} error={fieldErrors.password} />
      <ErrorMessage error={register.error} />
      <Button disabled={register.isPending}>Create account</Button>
      <p className="auth-switch">
        Do you have an account?{" "}
        <Link to="/sign-in" state={location.state}>
          Sign in
        </Link>
      </p>
    </AuthForm>
  );
}
