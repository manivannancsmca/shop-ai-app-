import { ProductPicture } from "./ProductPicture.jsx";

/** A small picture of a product with some text next to it: in the cart, in the wishlist and in the orders. */
export function ProductLine({ name, photoId, children }) {
  return (
    <div className="product-line">
      <ProductPicture name={name} photoId={photoId} />
      <div>{children}</div>
    </div>
  );
}
