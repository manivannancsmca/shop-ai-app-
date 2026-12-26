import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { PasswordField } from "../auth/PasswordField.jsx";

/** The email changes later, when the customer opens the link that we send to the new address. */
export function ChangeEmail({ email }) {
  const [isOpen, setIsOpen] = useState(false);
  const change = useMutation({
    mutationFn: (form) => request("POST", "/api/auth/change-email", form),
    onSuccess: () => setIsOpen(false),
  });

  function submit(event) {
    event.preventDefault();
    change.mutate(Object.fromEntries(new FormData(event.target)));
  }

  if (!isOpen) {
    return (
      <>
        <p>
          Email: {email}{" "}
          <button className="link-button" onClick={() => setIsOpen(true)}>
            Change email
          </button>
        </p>
        {change.isSuccess && (
          <p role="status">
            We sent a link to {change.variables.newEmail}. Open it in this browser within 30 minutes. Until then, your old email stays.
          </p>
        )}
      </>
    );
  }
  return (
    <form className="small-form" onSubmit={submit}>
      <Field label="New email" name="newEmail" type="email" autoComplete="email" maxLength={200}
        error={change.error?.fieldErrors?.newEmail} />
      <PasswordField label="Your password" name="password" autoComplete="current-password" />
      <ErrorMessage error={change.error} />
      <Button disabled={change.isPending}>Send link</Button>
      <Button type="button" variant="white" onClick={() => setIsOpen(false)}>
        Cancel
      </Button>
    </form>
  );
}
