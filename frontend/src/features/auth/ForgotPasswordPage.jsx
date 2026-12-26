import { useMutation } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { AuthForm } from "./AuthForm.jsx";

export function ForgotPasswordPage() {
  const [email, setEmail] = useState(""); // still in the field when the customer tries again
  const sendLink = useMutation({ mutationFn: () => request("POST", "/api/auth/forgot-password", { email }) });

  function submit(event) {
    event.preventDefault();
    sendLink.mutate();
  }

  return (
    <AuthForm onSubmit={submit}>
      <title>Forgot password | Kadai</title>
      {sendLink.isSuccess ? (
        <LinkSent email={email} onTryAgain={() => sendLink.reset()} />
      ) : (
        <>
          <span className="auth-icon">
            <Icon name="lock" />
          </span>
          <h1>Forgot password?</h1>
          <p>Write the email of your account. We send you a link to choose a new password.</p>
          <Field label="Email" name="email" type="email" autoComplete="email" maxLength={200} value={email}
            autoFocus={email !== ""} onChange={(event) => setEmail(event.target.value)} />
          <ErrorMessage error={sendLink.error} />
          <Button disabled={sendLink.isPending}>{sendLink.isPending ? "One moment..." : "Send link"}</Button>
        </>
      )}
      <p className="auth-switch">
        <Link to="/sign-in">Back to sign in</Link>
      </p>
    </AuthForm>
  );
}

/** We do not say if the account exists. Otherwise anyone could find out who is a customer. */
function LinkSent({ email, onTryAgain }) {
  const heading = useRef(null);

  // The form is gone. A screen reader reads the new heading, and the keyboard continues here
  useEffect(() => {
    heading.current.focus();
  }, []);

  return (
    <>
      <span className="auth-icon">
        <Icon name="mail" />
      </span>
      <h1 ref={heading} tabIndex={-1}>
        Look in your emails
      </h1>
      <p>
        If <strong>{email}</strong> has an account, we sent you a link.
      </p>
      <ol className="auth-steps">
        <li>Open the email from Kadai.</li>
        <li>Click the link. It works for 30 minutes.</li>
        <li>Choose a new password.</li>
      </ol>
      {/* The server sends at most one email per minute */}
      <p className="quiet">No email? Look in your spam folder, or wait one minute and try again.</p>
      <Button type="button" variant="white" onClick={onTryAgain}>
        Try again
      </Button>
    </>
  );
}
