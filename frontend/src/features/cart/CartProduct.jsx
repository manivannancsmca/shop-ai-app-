import { ProductPicture } from "../../shared/ProductPicture.jsx";

/** The picture of a product with its texts next to it, in the cart and in the wishlist. */
export function CartProduct({ item, children }) {
  return (
    <div className="cart-product">
      <ProductPicture name={item.name} photoId={item.photoId} />
      <div>{children}</div>
    </div>
  );
}
