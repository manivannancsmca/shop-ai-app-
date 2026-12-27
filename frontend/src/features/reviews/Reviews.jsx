import { useEffect, useRef, useState } from "react";
import { useLocation } from "react-router";
import { formatDate } from "../../shared/formatters.js";
import { Pagination } from "../../shop/Pagination.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { ReviewForm } from "./ReviewForm.jsx";
import { useReviews } from "./reviewHooks.js";
import { Stars } from "./Stars.jsx";

/** The reviews on the product page. If they cannot be loaded, the rest of the page still works. */
export function Reviews({ productId }) {
  const [page, setPage] = useState(0);
  const [sort, setSort] = useState("NEWEST_FIRST");
  const { data, error } = useReviews(productId, sort, page);
  const { isSignedIn } = useAuth();
  const section = useRef(null);
  const { hash } = useLocation();

  // The order page links to "/products/1#reviews". We wait for the reviews, because the page is too short before.
  const isLoaded = data !== undefined;
  useEffect(() => {
    if (hash === "#reviews" && isLoaded) {
      section.current.scrollIntoView();
    }
  }, [hash, isLoaded]);

  function changeSort(event) {
    setSort(event.target.value);
    setPage(0);
  }

  const newestFirst = sort === "NEWEST_FIRST";
  return (
    <section id="reviews" ref={section}>
      <div className="reviews-head">
        <h2>Reviews</h2>
        {data?.total > 0 && (
          <p>
            <strong>{data.averageRating}</strong> <Stars rating={data.averageRating} />{" "}
            <span className="quiet">{data.total === 1 ? "1 review" : `${data.total} reviews`}</span>
          </p>
        )}
        {data?.total > 1 && (
          <label className="reviews-sort">
            Sort by{" "}
            <select value={sort} onChange={changeSort}>
              <option value="NEWEST_FIRST">Newest first</option>
              <option value="BEST_FIRST">Best first</option>
              <option value="WORST_FIRST">Worst first</option>
            </select>
          </label>
        )}
      </div>
      {error && !data && <p>We cannot show the reviews now. Please try again later.</p>}
      {data?.total === 0 && <p>There are no reviews yet.</p>}
      {isSignedIn && <ReviewForm productId={productId} />}
      {data?.total > 0 && (
        <>
          <ul className="review-list">
            {data.reviews.map((review) => (
              <li key={review.id}>
                <div className="review-head">
                  <Stars rating={review.rating} />
                  <span className="quiet">Verified buyer, {formatDate(review.updatedAt)}</span>
                </div>
                <ReviewText text={review.text} />
              </li>
            ))}
          </ul>
          <Pagination label="Pages of reviews" page={data.page} size={data.size} total={data.total} onChange={setPage}
            previousText={newestFirst ? "Newer" : "Previous"} nextText={newestFirst ? "Older" : "Next"} />
        </>
      )}
    </section>
  );
}

const SHORT_LENGTH = 180;

/** A review can have 2000 characters. We show the start of a long one, so the page stays short. */
function ReviewText({ text }) {
  const [isOpen, setIsOpen] = useState(false);
  if (!text || text.length <= SHORT_LENGTH + 40) { // a button for only a few more words is no help
    return <p className="review-text">{text}</p>;
  }
  return (
    <p className="review-text">
      {isOpen ? text : `${text.slice(0, SHORT_LENGTH).trimEnd()}…`}{" "}
      <button type="button" className="link-button" aria-expanded={isOpen} onClick={() => setIsOpen(!isOpen)}>
        {isOpen ? "Show less" : "Read more"}
      </button>
    </p>
  );
}
