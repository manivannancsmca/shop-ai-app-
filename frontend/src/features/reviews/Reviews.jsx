import { useEffect, useRef, useState } from "react";
import { useLocation } from "react-router";
import { formatDate } from "../../shared/formatters.js";
import { useAuth } from "../auth/AuthProvider.jsx";
import { ReviewForm } from "./ReviewForm.jsx";
import { useReviews } from "./reviewHooks.js";
import { Stars } from "./Stars.jsx";

/** The reviews on the product page. If they cannot be loaded, the rest of the page still works. */
export function Reviews({ productId }) {
  const [page, setPage] = useState(0);
  const { data, error } = useReviews(productId, page);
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

  return (
    <section id="reviews" ref={section}>
      <h2>Reviews</h2>
      {error && !data && <p>We cannot show the reviews now. Please try again later.</p>}
      {data?.total === 0 && <p>There are no reviews yet.</p>}
      {data?.total > 0 && (
        <>
          <p>
            <Stars rating={data.averageRating} /> {data.averageRating} out of 5,{" "}
            {data.total === 1 ? "1 review" : `${data.total} reviews`}
          </p>
          <ul className="review-list">
            {data.reviews.map((review) => (
              <li key={review.id}>
                <Stars rating={review.rating} />
                <p className="review-text">{review.text}</p>
                <p className="quiet">Verified buyer, {formatDate(review.updatedAt)}</p>
              </li>
            ))}
          </ul>
          <ReviewPages list={data} onChange={setPage} />
        </>
      )}
      {isSignedIn && <ReviewForm productId={productId} />}
    </section>
  );
}

function ReviewPages({ list, onChange }) {
  const pages = Math.ceil(list.total / list.size);
  if (pages <= 1) {
    return null;
  }
  return (
    <nav className="pages" aria-label="Pages of reviews">
      <button className="button button-white" disabled={list.page === 0} onClick={() => onChange(list.page - 1)}>
        Newer
      </button>
      <span>
        Page {list.page + 1} of {pages}
      </span>
      <button className="button button-white" disabled={list.page + 1 >= pages} onClick={() => onChange(list.page + 1)}>
        Older
      </button>
    </nav>
  );
}
