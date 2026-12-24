/** 4 -> "★★★★☆". A screen reader says "4 out of 5 stars". */
export function Stars({ rating }) {
  const full = Math.round(rating);
  return (
    <span className="stars" role="img" aria-label={`${rating} out of 5 stars`}>
      {"★".repeat(full) + "☆".repeat(5 - full)}
    </span>
  );
}
