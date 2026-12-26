import { useMutation } from "@tanstack/react-query";
import { Link, useNavigate, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { AuthForm } from "./AuthForm.jsx";
import { NewPasswordField } from "./NewPasswordField.jsx";

/** The link in the "forgot password" email opens this page. */
export function ResetPasswordPage() {
  const [params] = useSearchParams();
  const navigate = useNavigate();
  const reset = useMutation({
    mutationFn: (newPassword) =>
      request("POST", "/api/auth/reset-password", { token: params.get("token") ?? "", newPassword }),
    onSuccess: () =>
      navigate("/sign-in", { replace: true, state: { message: "Your password was changed. Please sign in." } }),
  });

  function submit(event) {
    event.preventDefault();
    reset.mutate(new FormData(event.target).get("password"));
  }

  return (
    <AuthForm onSubmit={submit}>
      <title>New password | Kadai</title>
      <span className="auth-icon">
        <Icon name="lock" />
      </span>
      <h1>Choose a new password</h1>
      <p>After that you sign in with it.</p>
      <NewPasswordField label="New password" name="password" error={reset.error?.fieldErrors?.newPassword} />
      <ErrorMessage error={reset.error} />
      <Button disabled={reset.isPending}>Save password</Button>
      <p className="auth-switch">
        Does the link not work? <Link to="/forgot-password">Ask for a new link</Link>
      </p>
    </AuthForm>
  );
}
