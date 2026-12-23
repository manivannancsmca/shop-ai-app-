import { useMutation } from "@tanstack/react-query";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { request } from "../../shared/httpClient.js";

export function ForgotPasswordPage() {
  const sendLink = useMutation({ mutationFn: (email) => request("POST", "/api/auth/forgot-password", { email }) });

  function submit(event) {
    event.preventDefault();
    sendLink.mutate(new FormData(event.target).get("email"));
  }

  return (
    <form className="small-form" onSubmit={submit}>
      <title>Forgot password | Kadai</title>
      <h1>Forgot password?</h1>
      {sendLink.isSuccess ? (
        // We do not say if the account exists. Otherwise anyone could find out who is a customer.
        <p role="status">If this email has an account, we sent you a link. It works for 30 minutes.</p>
      ) : (
        <>
          <p>We send you a link to choose a new password.</p>
          <Field label="Email" name="email" type="email" autoComplete="email" />
          <ErrorMessage error={sendLink.error} />
          <button className="button" disabled={sendLink.isPending}>
            Send link
          </button>
        </>
      )}
    </form>
  );
}
