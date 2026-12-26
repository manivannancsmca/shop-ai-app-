import { useState } from "react";
import { useLocation } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { Button } from "../../shop/Button.jsx";
import { DeleteButton } from "../../shop/DeleteButton.jsx";
import { useDeleteReview, useOwnReview, useSaveReview } from "./reviewHooks.js";

/**
 * Writes a review, changes the old one or deletes it. Only for a customer who received the product.
 * The form is closed until the customer clicks on its title, so the page stays short.
 */
export function ReviewForm({ productId }) {
  const { data: ownReview } = useOwnReview(productId);
  const saveReview = useSaveReview(productId);
  const deleteReview = useDeleteReview(productId);
  const [formNumber, setFormNumber] = useState(1); // a new number makes a new, empty form
  const { hash } = useLocation();
  // The link "Review" on the order page goes to "/products/1#reviews". This customer wants to write now
  const [isOpen, setIsOpen] = useState(hash === "#reviews");

  if (!ownReview) {
    return null; // still loading, or the reviews do not work now
  }
  if (!ownReview.canReview) {
    return <p className="quiet">You can write a review after you bought and received this product.</p>;
  }

  function save(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    saveReview.mutate({ rating: Number(form.get("rating")), text: form.get("text") });
  }

  function askAndDelete() {
    if (window.confirm("Delete your review? You cannot undo this.")) {
      saveReview.reset(); // so "Your review is saved" disappears
      deleteReview.mutate(undefined, { onSuccess: () => setFormNumber(formNumber + 1) });
    }
  }

  const fieldErrors = saveReview.error?.fieldErrors ?? {};
  return (
    <div className="review-write">
      {ownReview.status === "HIDDEN" && (
        <p className="notice">
          {ownReview.rating
            ? "The shop has hidden your review. Other customers cannot see it."
            : "The shop had hidden your last review. Other customers see a new one only after the shop has checked it."}
        </p>
      )}
      <details open={isOpen} onToggle={(event) => setIsOpen(event.currentTarget.open)}>
        <summary>{ownReview.rating ? "Your review" : "Write a review"}</summary>
        <form key={formNumber} onSubmit={save}>
          <Field as="select" label="Stars" name="rating" defaultValue={ownReview.rating ?? ""} error={fieldErrors.rating}>
            <option value="">Please choose</option>
            <option value="5">5: very good</option>
            <option value="4">4: good</option>
            <option value="3">3: okay</option>
            <option value="2">2: not good</option>
            <option value="1">1: bad</option>
          </Field>
          <Field as="textarea" label="What do you think about it?" name="text" rows={4} maxLength={2000}
            defaultValue={ownReview.text ?? ""} error={fieldErrors.text} />
          <p className="quiet">Everybody can read it. We do not show your name, so please write no personal data.</p>
          <ErrorMessage error={saveReview.error ?? deleteReview.error} />
          <div className="detail-buttons">
            <Button disabled={saveReview.isPending}>{ownReview.rating ? "Save changes" : "Send review"}</Button>
            {ownReview.rating && (
              <DeleteButton disabled={deleteReview.isPending} onClick={askAndDelete}>
                Delete my review
              </DeleteButton>
            )}
          </div>
          <p role="status">{saveReview.isSuccess && "Thank you. Your review is saved."}</p>
        </form>
      </details>
    </div>
  );
}
