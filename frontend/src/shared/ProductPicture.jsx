import { useState } from "react";
import { findDrawing } from "./productDrawings.jsx";

/**
 * The photo of the product. Without a photo, or if it cannot be loaded, we show a drawing.
 * For the picture of a category, leave out the name.
 */
export function ProductPicture({ name, category, photoId }) {
  const [brokenPhotoId, setBrokenPhotoId] = useState(null);

  if (photoId && photoId !== brokenPhotoId) {
    return (
      <div className="picture">
        {/* alt="": the product name is next to the picture, so a screen reader can skip it */}
        <img src={`/api/product-photos/${photoId}`} alt="" loading="lazy" onError={() => setBrokenPhotoId(photoId)} />
      </div>
    );
  }
  return (
    <div className="picture">
      {/* aria-hidden: the product name is next to the picture, so a screen reader can skip it */}
      <svg viewBox="0 0 200 150" aria-hidden="true">
        {findDrawing(name, category)}
      </svg>
    </div>
  );
}
