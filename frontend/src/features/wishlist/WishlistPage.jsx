import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { useCart, useSetQuantity } from "../cart/cartHooks.js";
import { useStock } from "../catalogue/catalogueHooks.js";
import { StockText } from "../catalogue/StockText.jsx";
import { useWishlist, useWishlistChange } from "./wishlistHooks.js";

export function WishlistPage() {
  const { data: wishlist, error } = useWishlist();

  return (
    <>
      <title>Wishlist | Kadai</title>
      <h1>Wishlist</h1>
      <ErrorMessage error={error} />
      {wishlist?.items.length === 0 && (
        <p>
          Your wishlist is empty. <Link to="/search">See all products</Link>
        </p>
      )}
      {wishlist?.items.length > 0 && <WishlistItems items={wishlist.items} />}
    </>
  );
}

function WishlistItems({ items }) {
  const stock = useStock(items.map((item) => item.productId));
  const { data: cart } = useCart();
  const setQuantity = useSetQuantity();
  const remove = useWishlistChange("DELETE");
  const isBusy = !cart || setQuantity.isPending || remove.isPending;

  function moveToCart(productId) {
    // If the product is already in the cart, its quantity stays the same
    const quantity = cart.items.find((item) => item.productId === productId)?.quantity ?? 1;
    setQuantity.mutate({ productId, quantity }, { onSuccess: () => remove.mutate(productId) });
  }

  return (
    <>
      <ErrorMessage error={setQuantity.error ?? remove.error} />
      <ul className="cart-items">
        {items.map((item) => (
          <li key={item.productId}>
            <div>
              {item.canBeBought ? (
                <>
                  <Link to={`/products/${item.productId}`}>{item.name}</Link>
                  <StockText stock={stock} productId={item.productId} />
                </>
              ) : (
                <>
                  {item.name}
                  <p className="stock stock-out">No longer sold.</p>
                </>
              )}
              <button className="link-button" aria-label={`Remove ${item.name}`} disabled={isBusy}
                onClick={() => remove.mutate(item.productId)}>
                Remove
              </button>
            </div>
            <button className="button button-white" aria-label={`Move ${item.name} to cart`}
              disabled={isBusy || !item.canBeBought || (stock && !stock.get(item.productId))}
              onClick={() => moveToCart(item.productId)}>
              Move to cart
            </button>
            <strong>{formatPrice(item.price)}</strong>
          </li>
        ))}
      </ul>
    </>
  );
}
