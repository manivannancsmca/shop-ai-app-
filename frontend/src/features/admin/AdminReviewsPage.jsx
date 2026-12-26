import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { Stars } from "../reviews/Stars.jsx";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";

const TABS = [["", "All"], ["VISIBLE", "Visible"], ["HIDDEN", "Hidden"]];

export function AdminReviewsPage() {
  const address = useListAddress();
  const filter = new URLSearchParams({ q: address.text, page: address.page, size: address.size });
  if (address.status) filter.set("status", address.status);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/reviews", filter);

  return (
    <>
      <title>Reviews | Kadai admin</title>
      <h1>Reviews</h1>
      <p className="quiet">Hide a review with bad words or personal data. A bad rating alone is no reason to hide it.</p>
      <ListBox name="Reviews" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={TABS}
        placeholder="Product, SKU or review" list={data} emptyText="There are no reviews here.">
        <ul className="item-list" aria-busy={isPlaceholderData}>
          {data?.reviews.map((review) => (
            <Review key={review.id} review={review} />
          ))}
        </ul>
      </ListBox>
    </>
  );
}

function Review({ review }) {
  const isHidden = review.status === "HIDDEN";
  const change = useAdminChange("POST", `/api/admin/reviews/${review.id}/${isHidden ? "show" : "hide"}`);

  return (
    <li>
      <div className="item-head">
        <Link to={`/admin/products/${review.productId}`}>{review.productName}</Link>
        <Stars rating={review.rating} />
        {isHidden ? <Badge tone="warning">Hidden</Badge> : <Badge tone="success">Visible</Badge>}
        <span className="quiet">{formatDateTime(review.updatedAt)}</span>
      </div>
      <p className="review-text">{review.text}</p>
      <ErrorMessage error={change.error} />
      <div className="row-actions">
        {/* The version tells the server which text we have read */}
        <button className="button button-white button-small" disabled={change.isPending}
          onClick={() => change.mutate({ version: review.version })}>
          {isHidden ? "Show" : "Hide"}
        </button>
      </div>
    </li>
  );
}
