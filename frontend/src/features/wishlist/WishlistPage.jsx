import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { ProductLine } from "../../shared/ProductLine.jsx";
import { Button } from "../../shop/Button.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useCart, useSetQuantity } from "../cart/cartHooks.js";
import { useStock } from "../catalogue/catalogueHooks.js";
import { StockText } from "../catalogue/StockText.jsx";
import { countStep } from "../visits/visits.js";
import { useWishlist, useWishlistChange } from "./wishlistHooks.js";

export function WishlistPage() {
  const { data: wishlist, error } = useWishlist();

  return (
    <>
      <title>Wishlist | Kadai</title>
      <h1>Wishlist</h1>
      <ErrorMessage error={error} />
      {!wishlist && !error && <Loading />}
      {wishlist?.items.length === 0 && (
        <EmptyState icon="heart" text="Your wishlist is empty." to="/search" linkText="See all products" />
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
    setQuantity.mutate(
      { productId, quantity },
      {
        onSuccess: () => {
          countStep("ADD_TO_CART");
          remove.mutate(productId);
        },
      },
    );
  }

  return (
    <>
      <ErrorMessage error={setQuantity.error ?? remove.error} />
      <p className="quiet">We send you an email if one of these products gets cheaper.</p>
      <ul className="cart-items">
        {items.map((item) => (
          <li key={item.productId}>
            <ProductLine name={item.name} photoId={item.photoId}>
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
            </ProductLine>
            <Button variant="white" size="small" icon="cart" aria-label={`Move to cart: ${item.name}`}
              disabled={isBusy || !item.canBeBought || (stock && !stock.get(item.productId))}
              onClick={() => moveToCart(item.productId)}>
              Move to cart
            </Button>
            <strong>{formatPrice(item.price)}</strong>
          </li>
        ))}
      </ul>
    </>
  );
}
