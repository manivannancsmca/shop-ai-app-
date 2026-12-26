import { useMutation } from "@tanstack/react-query";
import { Link, Navigate, useLocation } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { AuthForm } from "./AuthForm.jsx";
import { useAuth } from "./AuthProvider.jsx";
import { BackToLastPage } from "./BackToLastPage.jsx";
import { NewPasswordField } from "./NewPasswordField.jsx";

const REASONS = [
  { icon: "box", text: "See where your order is" },
  { icon: "heart", text: "Keep the products you like" },
  { icon: "chat", text: "Ask Kadai about your orders" },
];

export function RegisterPage() {
  const { isSignedIn, signIn } = useAuth();
  const location = useLocation();

  const register = useMutation({
    mutationFn: async ({ fullName, email, password }) => {
      await request("POST", "/api/auth/register", { fullName, email, password });
      // The account exists now. If only the sign-in fails, this is no error of the form (see below)
      await signIn(email, password).catch(() => {});
    },
  });

  if (isSignedIn) {
    return <BackToLastPage />;
  }
  if (register.isSuccess) {
    const message = "Your account is ready. Please sign in.";
    return <Navigate to="/sign-in" state={{ ...location.state, message }} replace />;
  }

  function submit(event) {
    event.preventDefault();
    register.mutate(Object.fromEntries(new FormData(event.target)));
  }

  const fieldErrors = register.error?.fieldErrors ?? {};
  const isEmailUsed = register.error?.code === "EMAIL_ALREADY_USED";
  return (
    <AuthForm title="One account for all your shopping" reasons={REASONS} onSubmit={submit}>
      <title>Create an account | Kadai</title>
      <h1>Create an account</h1>
      <p>You need only a name, an email and a password.</p>
      <div className="checked-fields">
        <Field label="Full name" name="fullName" autoComplete="name" maxLength={100} error={fieldErrors.fullName} />
        <Field label="Email" name="email" type="email" autoComplete="email" maxLength={200}
          hint="We write you about your orders."
          error={isEmailUsed ? <EmailUsed email={register.variables.email} /> : fieldErrors.email} />
      </div>
      <NewPasswordField name="password" error={fieldErrors.password} />
      {!isEmailUsed && <ErrorMessage error={register.error} />}
      <Button disabled={register.isPending}>{register.isPending ? "One moment..." : "Create account"}</Button>
      <p className="auth-switch">
        Do you have an account?{" "}
        <Link to="/sign-in" state={location.state}>
          Sign in
        </Link>
      </p>
    </AuthForm>
  );
}

/** The error is next to the email, with the two ways that help. role="alert" makes a screen reader say it. */
function EmailUsed({ email }) {
  const location = useLocation();
  const state = { ...location.state, email }; // so nobody has to write it again
  return (
    <span role="alert">
      This email has an account already.{" "}
      <Link to="/sign-in" state={state}>
        Sign in
      </Link>{" "}
      or{" "}
      <Link to="/forgot-password" state={state}>
        choose a new password
      </Link>
      .
    </span>
  );
}
