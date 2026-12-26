import { useMutation } from "@tanstack/react-query";
import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Button } from "../../shop/Button.jsx";
import { DeleteButton } from "../../shop/DeleteButton.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { PasswordField } from "../auth/PasswordField.jsx";

/** Asks for the password, because somebody else could sit at the open page. */
export function DeleteAccount() {
  const { deleteAccount } = useAuth();
  const [isOpen, setIsOpen] = useState(false);
  const remove = useMutation({ mutationFn: deleteAccount });

  function submit(event) {
    event.preventDefault();
    remove.mutate(new FormData(event.target).get("password"));
  }

  if (!isOpen) {
    return (
      <DeleteButton onClick={() => setIsOpen(true)}>Delete my account</DeleteButton>
    );
  }
  return (
    <section className="card delete-card">
      <h2>Delete my account</h2>
      <p>You cannot undo this. We delete your name, email, addresses, cart, wishlist, messages, questions and reviews.</p>
      <p>We must keep your old orders for the bookkeeping, but without your name and address. You can no longer return a product.</p>
      <form className="detail-form" onSubmit={submit}>
        <PasswordField label="Your password" name="password" autoComplete="current-password" required />
        <ErrorMessage error={remove.error} />
        <div className="detail-buttons">
          <Button variant="delete" icon="trash" disabled={remove.isPending}>
            Delete for ever
          </Button>
          <Button type="button" variant="white" onClick={() => setIsOpen(false)}>
            Keep my account
          </Button>
        </div>
      </form>
    </section>
  );
}
