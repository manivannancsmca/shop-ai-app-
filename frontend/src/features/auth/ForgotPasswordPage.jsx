import { useMutation } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { Link, useLocation } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { AuthForm } from "./AuthForm.jsx";
import { ResetSteps } from "./ResetSteps.jsx";
import { ShoppingNote } from "./ShoppingNote.jsx";

const WAIT_SECONDS = 60; // the server sends at most one email per minute

export function ForgotPasswordPage() {
  const location = useLocation();
  const [email, setEmail] = useState(location.state?.email ?? ""); // the sign-in page may know it already
  const [isSent, setIsSent] = useState(false);
  const sendLink = useMutation({
    mutationFn: () => request("POST", "/api/auth/forgot-password", { email }),
    onSuccess: () => setIsSent(true),
  });

  function submit(event) {
    event.preventDefault();
    sendLink.mutate();
  }

  function writeOtherEmail() {
    sendLink.reset(); // forgets the last error
    setIsSent(false);
  }

  return (
    <AuthForm picture={<ShoppingNote />} title="It happens to everyone"
      text="Your orders and your wishlist are safe." onSubmit={submit}>
      <title>Forgot password | Kadai</title>
      <ResetSteps current={isSent ? 2 : 1} />
      {isSent ? (
        <LinkSent email={email} sendLink={sendLink} onOtherEmail={writeOtherEmail} />
      ) : (
        <>
          <h1>Forgot password?</h1>
          <p>Write the email of your account. We send you a link to choose a new password.</p>
          <Field label="Email" name="email" type="email" autoComplete="email" maxLength={200} value={email}
            onChange={(event) => setEmail(event.target.value)} />
          <ErrorMessage error={sendLink.error} />
          <Button disabled={sendLink.isPending}>{sendLink.isPending ? "One moment..." : "Send link"}</Button>
        </>
      )}
      <p className="auth-switch">
        <Link to="/sign-in" state={{ ...location.state, email }}>
          Back to sign in
        </Link>
      </p>
    </AuthForm>
  );
}

/** We do not say if the account exists. Otherwise anyone could find out who is a customer. */
function LinkSent({ email, sendLink, onOtherEmail }) {
  const heading = useRef(null);
  const [seconds, setSeconds] = useState(WAIT_SECONDS);
  const [isSentAgain, setIsSentAgain] = useState(false);

  // The form is gone. A screen reader reads the new heading, and the keyboard continues here
  useEffect(() => {
    heading.current.focus();
  }, []);

  // Counts down to 0
  useEffect(() => {
    if (seconds === 0) {
      return;
    }
    const timer = setTimeout(() => setSeconds(seconds - 1), 1000);
    return () => clearTimeout(timer);
  }, [seconds]);

  function sendAgain() {
    setIsSentAgain(false);
    sendLink.mutate(undefined, {
      onSuccess: () => {
        setSeconds(WAIT_SECONDS);
        setIsSentAgain(true);
      },
    });
  }

  return (
    <>
      <h1 ref={heading} tabIndex={-1}>
        Look in your emails
      </h1>
      <p>
        If <strong>{email}</strong> has an account, we sent you a link. Click it to choose a new password. It works for
        30 minutes.
      </p>
      <p className="sent-help">
        No email? Look in your spam folder, or{" "}
        <button type="button" className="link-button" onClick={onOtherEmail}>
          use another email
        </button>
        .
      </p>
      <p role="status">{isSentAgain && "We sent it again. Please use the newest email."}</p>
      <ErrorMessage error={sendLink.error} />
      <Button type="button" variant="white" disabled={seconds > 0 || sendLink.isPending} onClick={sendAgain}>
        {seconds > 0 ? `Send again in ${seconds} seconds` : "Send again"}
      </Button>
    </>
  );
}
