import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { Stars } from "../reviews/Stars.jsx";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { PageButtons } from "./PageButtons.jsx";

export function AdminReviewsPage() {
  const [params, setParams] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/reviews", params);

  function chooseStatus(event) {
    setParams(event.target.value ? { status: event.target.value } : {});
  }

  return (
    <>
      <title>Reviews | Kadai admin</title>
      <h1>Reviews</h1>
      <p className="quiet">Hide a review with bad words or personal data. A bad rating alone is no reason to hide it.</p>
      <div className="admin-filters">
        <Field as="select" label="Status" value={params.get("status") ?? ""} onChange={chooseStatus} required={false}>
          <option value="">All</option>
          <option value="VISIBLE">Visible</option>
          <option value="HIDDEN">Hidden</option>
        </Field>
      </div>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>There are no reviews here.</p>}
      {data?.reviews.length > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Review</th>
                <th>Written</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {data.reviews.map((review) => (
                <ReviewRow key={review.id} review={review} />
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <PageButtons list={data} />}
    </>
  );
}

function ReviewRow({ review }) {
  const isHidden = review.status === "HIDDEN";
  const change = useAdminChange("POST", `/api/admin/reviews/${review.id}/${isHidden ? "show" : "hide"}`);

  return (
    <tr>
      <td>
        <Link to={`/admin/products/${review.productId}`}>{review.productName}</Link>
        <p>
          <Stars rating={review.rating} />
        </p>
        <p className="review-text">{review.text}</p>
        <ErrorMessage error={change.error} />
      </td>
      <td>{formatDateTime(review.updatedAt)}</td>
      <td>{isHidden ? <Badge tone="warning">Hidden</Badge> : <Badge tone="success">Visible</Badge>}</td>
      <td>
        {/* The version tells the server which text we have read */}
        <button className="button button-white" disabled={change.isPending}
          onClick={() => change.mutate({ version: review.version })}>
          {isHidden ? "Show" : "Hide"}
        </button>
      </td>
    </tr>
  );
}
