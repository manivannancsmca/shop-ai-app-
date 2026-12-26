import { useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { Button } from "../../shop/Button.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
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
      <div className="cart-head">
        <div>
          <h1>Wishlist</h1>
          {wishlist?.items.length > 0 && (
            <p className="quiet">We send you an email if one of these products gets cheaper.</p>
          )}
        </div>
        {wishlist?.items.length > 0 && (
          <Link className="more-link" to="/search">
            Continue shopping <Icon name="arrow" />
          </Link>
        )}
      </div>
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
  const [moved, setMoved] = useState(""); // the name of the product that went to the cart
  const isBusy = !cart || setQuantity.isPending || remove.isPending;

  function moveToCart({ productId, name }) {
    setMoved("");
    // If the product is already in the cart, its quantity stays the same
    const quantity = cart.items.find((item) => item.productId === productId)?.quantity ?? 1;
    setQuantity.mutate(
      { productId, quantity },
      {
        onSuccess: () => {
          countStep("ADD_TO_CART");
          setMoved(name);
          remove.mutate(productId);
        },
      },
    );
  }

  return (
    <>
      <p role="status" className="wish-moved">
        {moved && (
          <>
            {moved} is in your cart now. <Link to="/cart">Open the cart</Link>
          </>
        )}
      </p>
      <ErrorMessage error={setQuantity.error ?? remove.error} />
      <ul className="product-grid">
        {items.map((item) => (
          <li key={item.productId}>
            <WishlistCard item={item} stock={stock} isBusy={isBusy} onMove={() => moveToCart(item)}
              onRemove={() => remove.mutate(item.productId)} />
          </li>
        ))}
      </ul>
    </>
  );
}

function WishlistCard({ item, stock, isBusy, onMove, onRemove }) {
  const isOutOfStock = stock && !stock.get(item.productId);
  const content = (
    <>
      <ProductPicture name={item.name} photoId={item.photoId} />
      <div className="product-card-text">
        <h3>{item.name}</h3>
        <p className="price">{formatPrice(item.price)}</p>
        {item.canBeBought ? (
          <StockText stock={stock} productId={item.productId} />
        ) : (
          <p className="stock stock-out">No longer sold</p>
        )}
      </div>
    </>
  );
  return (
    <article className="product-card wish-card">
      {/* A product that is no longer sold has no page */}
      {item.canBeBought ? (
        <Link to={`/products/${item.productId}`}>{content}</Link>
      ) : (
        <div className="wish-gone">{content}</div>
      )}
      <button className="wish-remove" aria-label={`Remove ${item.name}`} title="Remove" disabled={isBusy}
        onClick={onRemove}>
        <Icon name="close" />
      </button>
      <div className="product-card-action">
        <Button size="small" icon="cart" aria-label={`Move to cart: ${item.name}`}
          disabled={isBusy || !item.canBeBought || isOutOfStock} onClick={onMove}>
          Move to cart
        </Button>
      </div>
    </article>
  );
}
