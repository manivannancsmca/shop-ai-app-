import { useState } from "react";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { useExtraPhotoIds } from "./catalogueHooks.js";

/** The big picture of the product page. With several photos, there are small ones below to choose from. */
export function ProductGallery({ product }) {
  const { data: extraPhotoIds = [] } = useExtraPhotoIds(product.id);
  const [chosen, setChosen] = useState(0);
  // Without a main photo, the first extra photo takes its place
  const photoIds = [product.photoId, ...extraPhotoIds].filter(Boolean);

  return (
    <div className="product-gallery">
      <ProductPicture name={product.name} category={product.category} photoId={photoIds[chosen]} />
      {photoIds.length > 1 && (
        <div className="photo-choice" role="group" aria-label="Photos">
          {photoIds.map((photoId, index) => (
            <button key={photoId} type="button" aria-label={`Photo ${index + 1} of ${photoIds.length}`}
              aria-pressed={index === chosen} onClick={() => setChosen(index)}>
              <img src={`/api/product-photos/${photoId}`} alt="" />
            </button>
          ))}
        </div>
      )}
    </div>
  );
}
