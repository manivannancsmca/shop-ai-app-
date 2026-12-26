import { useState } from "react";
import { formatDateTime } from "../../shared/formatters.js";
import { Stars } from "../reviews/Stars.jsx";
import { useAdminList } from "./adminHooks.js";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ReviewDetails } from "./ReviewDetails.jsx";
import { ReviewStatus } from "./ReviewStatus.jsx";
import { SidePanel } from "./SidePanel.jsx";

const TABS = [["", "All"], ["VISIBLE", "Visible"], ["HIDDEN", "Hidden"]];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminReviewsPage() {
  const address = useListAddress();
  const { params, text, status, page, size, change } = address;
  const filter = new URLSearchParams({ q: text, page, size });
  if (status) filter.set("status", status);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/reviews", filter);
  const [chosen, setChosen] = useState(null);
  const [saved, setSaved] = useState("");

  function choose(review) {
    setSaved("");
    setChosen(review);
  }

  return (
    <div className="list-page">
      <title>Reviews | Kadai admin</title>
      <div className="ai-head">
        <div>
          <h1>Reviews</h1>
          {!saved && <p className="quiet ai-note">Click a review to read all of it, to hide it or to show it again.</p>}
          <p className="ai-note saved-note" role="status">{saved}</p>
        </div>
        <ListSearch name="Reviews" placeholder="Product, SKU or review" text={text}
          onSearch={(q) => change({ q }, { replace: true })} />
      </div>
      <ListBox name="Reviews" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={TABS}
        list={data} emptyText="There are no reviews here.">
        <ReviewRows key={params.toString()} reviews={data?.reviews} isOld={isPlaceholderData} onChoose={choose} />
      </ListBox>
      {chosen && (
        <SidePanel label="Review" onClosed={() => setChosen(null)}>
          {(close) => (
            // The customer can change the text while the panel is open, so we take the newest one from the list
            <ReviewDetails review={data?.reviews.find((review) => review.id === chosen.id) ?? chosen} close={close}
              onSaved={(result) => setSaved(`${result}: the review of ${chosen.productName}.`)} />
          )}
        </SidePanel>
      )}
    </div>
  );
}

function ReviewRows({ reviews, isOld, onChoose }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list all-reviews" tabIndex={0} role="group" aria-label="Reviews" aria-busy={isOld}>
      <table>
        <thead>
          <tr>
            <th>Product</th>
            <th>Stars</th>
            <th>Review</th>
            <th>Written</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {reviews.map((review) => (
            // The button covers the row, so only a title on the row can show the texts that are cut
            <tr key={review.id} title={`${review.productName}\n${review.text}`}>
              <td>
                <button className="link-button" onClick={() => onChoose(review)}>
                  {review.productName}
                </button>
              </td>
              <td>
                <Stars rating={review.rating} />
              </td>
              <td>{review.text || "The customer deleted the text."}</td>
              <td>{formatDateTime(review.updatedAt)}</td>
              <td>
                <ReviewStatus status={review.status} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
