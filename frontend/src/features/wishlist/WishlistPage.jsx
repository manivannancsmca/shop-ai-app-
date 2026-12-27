import { useIsFetching } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { Button } from "../../shop/Button.jsx";
import { DeleteButton } from "../../shop/DeleteButton.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useCart, useSetQuantity } from "../cart/cartHooks.js";
import { useStock } from "../catalogue/catalogueHooks.js";
import { StockText } from "../catalogue/StockText.jsx";
import { countStep } from "../visits/visits.js";
import { canBeMoved, movedText } from "./moveAll.js";
import { useMoveAll, useWishlist, useWishlistChange } from "./wishlistHooks.js";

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
      {!wishlist && !error && <Loading shape="lines" />}
      {wishlist && <WishlistItems items={wishlist.items} />}
    </>
  );
}

function WishlistItems({ items }) {
  const { stock, isStockLoading } = useWishlistStock(items.map((item) => item.productId));
  const { data: cart } = useCart();
  const setQuantity = useSetQuantity();
  const remove = useWishlistChange("DELETE");
  const moveAll = useMoveAll();
  const [message, setMessage] = useState(""); // what went to the cart
  const isChanging = setQuantity.isPending || remove.isPending || moveAll.isPending;
  const isBusy = !cart || isChanging;
  const area = useRef(null);
  const changedCard = useRef(null); // the place of the clicked product in the list, 0 is the first

  // The clicked button disappears. Without this, the keyboard would start again at the top of the page.
  // The focus goes to the whole card, so a second "Enter" does not remove the next product too
  useEffect(() => {
    if (changedCard.current === null || isChanging) return;
    const cards = [...area.current.querySelectorAll(".wish-card")];
    const next = cards[changedCard.current] ?? cards.at(-1) ?? area.current;
    changedCard.current = null;
    // Do nothing if the customer is already at another place of the page
    if (document.activeElement === document.body) next.focus();
  }, [items, isChanging]);

  /** Before a new change: the text and the errors of the last one are old. */
  function clearMessages() {
    setMessage("");
    setQuantity.reset();
    remove.reset();
    moveAll.reset();
  }

  function removeItem({ productId }) {
    clearMessages();
    changedCard.current = items.findIndex((item) => item.productId === productId);
    remove.mutate(productId);
  }

  function moveToCart({ productId, name }) {
    clearMessages();
    changedCard.current = items.findIndex((item) => item.productId === productId);
    // If the product is already in the cart, its quantity stays the same
    const quantity = cart.items.find((item) => item.productId === productId)?.quantity ?? 1;
    setQuantity.mutate(
      { productId, quantity },
      {
        onSuccess: () => {
          countStep("ADD_TO_CART");
          setMessage(`${name} is in your cart now.`);
          remove.mutate(productId);
        },
      },
    );
  }

  function moveAllToCart() {
    clearMessages();
    changedCard.current = 0;
    moveAll.mutate(items.filter((item) => canBeMoved(item, stock)), {
      onSuccess: ({ moved, isCartFull }) => setMessage(movedText(moved, items.length - moved, isCartFull)),
    });
  }

  return (
    <div ref={area} tabIndex={-1}>
      <p role="status" className="wish-moved">
        {message && (
          <>
            {message} <Link to="/cart">Open the cart</Link>
          </>
        )}
      </p>
      <ErrorMessage error={setQuantity.error ?? remove.error ?? moveAll.error} />
      {items.length > 1 && (
        <p className="wish-all">
          <Button icon="cart" onClick={moveAllToCart}
            disabled={isBusy || isStockLoading || !items.some((item) => canBeMoved(item, stock))}>
            Move all to cart
          </Button>
        </p>
      )}
      {items.length === 0 ? (
        <EmptyState icon="heart" text="Your wishlist is empty." to="/search" linkText="See all products" />
      ) : (
        <ul className="product-grid">
          {items.map((item) => (
            <li key={item.productId}>
              <WishlistCard item={item} stock={stock} isBusy={isBusy} isStockLoading={isStockLoading}
                onMove={() => moveToCart(item)} onRemove={() => removeItem(item)} />
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}

/** Asks for the stock again only when there is a new product, and not after each product that goes away. */
function useWishlistStock(productIds) {
  const [askedIds, setAskedIds] = useState(productIds);
  if (productIds.some((id) => !askedIds.includes(id))) setAskedIds(productIds);
  const stock = useStock(askedIds);
  const isFetching = useIsFetching({ queryKey: ["stock"] }) > 0;
  return { stock, isStockLoading: !stock && isFetching };
}

function WishlistCard({ item, stock, isBusy, isStockLoading, onMove, onRemove }) {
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
    <article className="product-card wish-card" tabIndex={-1} aria-label={item.name}>
      {/* A product that is no longer sold has no page */}
      {item.canBeBought ? (
        <Link to={`/products/${item.productId}`}>{content}</Link>
      ) : (
        <div className="wish-gone">{content}</div>
      )}
      <DeleteButton className="wish-remove" label={`Remove ${item.name}`} disabled={isBusy} onClick={onRemove} />
      <div className="product-card-action">
        <Button size="small" icon="cart" aria-label={`Move to cart: ${item.name}`}
          disabled={isBusy || isStockLoading || !canBeMoved(item, stock)} onClick={onMove}>
          Move to cart
        </Button>
      </div>
    </article>
  );
}
