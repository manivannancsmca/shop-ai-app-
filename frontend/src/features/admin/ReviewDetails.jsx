import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { Stars } from "../reviews/Stars.jsx";
import { useAdminChange } from "./adminHooks.js";
import { PanelHead } from "./SidePanel.jsx";
import { ReviewStatus } from "./ReviewStatus.jsx";

/** One review in the side panel. The admin reads the whole text, and then hides it or shows it again. */
export function ReviewDetails({ review, close, onSaved }) {
  const isHidden = review.status === "HIDDEN";
  const isDeleted = !review.text; // only a hidden review stays in the list after the customer deleted it
  const change = useAdminChange("POST", `/api/admin/reviews/${review.id}/${isHidden ? "show" : "hide"}`, () =>
    onSaved(isHidden ? "Customers see it again" : "Hidden"),
  );

  return (
    <>
      <PanelHead title={review.productName} close={close}>
        <p className="quiet">
          <Stars rating={review.rating} />
          <ReviewStatus status={review.status} />
          {formatDateTime(review.updatedAt)}
          <Link to={`/admin/products/${review.productId}`}>Open the product</Link>
        </p>
      </PanelHead>
      <div className="panel-body">
        <section className="panel-box text-box">
          <h3>Review</h3>
          <p className="review-text">{review.text || "The customer deleted the text."}</p>
        </section>
        <p className="quiet ai-note">
          {isHidden
            ? isDeleted
              ? "If this customer writes a new review for the product, it is hidden until you show it."
              : "Customers do not see this review now."
            : "Hide a review with bad words or personal data. A bad rating alone is no reason to hide it."}
        </p>
      </div>
      <footer className="panel-foot">
        <ErrorMessage error={change.error} />
        <button type="button" className="button button-white" onClick={close}>
          Close
        </button>
        {/* The version tells the server which text we have read */}
        <button type="button" className={isHidden ? "button" : "button button-red"} disabled={isDeleted || change.isPending}
          onClick={() => change.mutate({ version: review.version }, { onSuccess: close })}>
          {isHidden ? "Show review" : "Hide review"}
        </button>
      </footer>
    </>
  );
}
