import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Button } from "../../shop/Button.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { PasswordField } from "../auth/PasswordField.jsx";
import { DetailRow } from "./DetailRow.jsx";

/** Asks for the old password too, because somebody else could sit at the open page. */
export function ChangePassword() {
  const { changePassword } = useAuth();
  const [isOpen, setIsOpen] = useState(false);
  const change = useMutation({
    mutationFn: ({ currentPassword, newPassword }) => changePassword(currentPassword, newPassword),
    onSuccess: () => setIsOpen(false),
  });

  function submit(event) {
    event.preventDefault();
    change.mutate(Object.fromEntries(new FormData(event.target)));
  }

  return (
    <DetailRow icon="lock" label="Password" value="••••••••••" buttonText="Change password" isOpen={isOpen} onOpen={() => setIsOpen(true)}>
      {!isOpen && change.isSuccess && <p role="status">Your password was changed. All your other devices are signed out.</p>}
      {isOpen && (
        <form className="detail-form" onSubmit={submit}>
          <PasswordField label="Old password" name="currentPassword" autoComplete="current-password" />
          <PasswordField label="New password (10 characters or more)" name="newPassword" autoComplete="new-password"
            minLength={10} maxLength={72} error={change.error?.fieldErrors?.newPassword} />
          <ErrorMessage error={change.error} />
          <div className="detail-buttons">
            <Button disabled={change.isPending}>Save password</Button>
            <Button type="button" variant="white" onClick={() => setIsOpen(false)}>
              Cancel
            </Button>
          </div>
        </form>
      )}
    </DetailRow>
  );
}
