import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { ProductLine } from "../../shared/ProductLine.jsx";
import { QuantityPicker } from "../../shared/QuantityPicker.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useStock } from "../catalogue/catalogueHooks.js";
import { StockText } from "../catalogue/StockText.jsx";
import { CheckoutForm } from "../orders/CheckoutForm.jsx";
import { useCart, useRemoveItem, useSetQuantity } from "./cartHooks.js";

export function CartPage() {
  const { data: cart, error } = useCart();

  if (error) {
    return <ErrorMessage error={error} />;
  }
  if (!cart) {
    return <Loading />;
  }
  const pieces = cart.items.reduce((sum, item) => sum + item.quantity, 0);
  return (
    <>
      <title>Cart | Kadai</title>
      <div className="cart-head cart-title">
        <h1>
          Cart and checkout
          {pieces > 0 && <span className="cart-pieces">{pieces === 1 ? "1 piece" : `${pieces} pieces`}</span>}
        </h1>
        {cart.items.length > 0 && (
          <Link className="more-link" to="/search">
            Continue shopping <Icon name="arrow" />
          </Link>
        )}
      </div>
      {cart.items.length === 0 ? (
        <EmptyState icon="cart" text="Your cart is empty." to="/search" linkText="See all products" />
      ) : (
        <CheckoutForm cart={cart}>
          <CartItems items={cart.items} />
        </CheckoutForm>
      )}
    </>
  );
}

function CartItems({ items }) {
  const stock = useStock(items.map((item) => item.productId));
  const setQuantity = useSetQuantity();
  const removeItem = useRemoveItem();
  const isBusy = setQuantity.isPending || removeItem.isPending;

  return (
    <>
      <ul className="cart-items">
        {items.map((item) => (
          <li key={item.productId}>
            <ProductLine name={item.name} photoId={item.photoId}>
              <Link to={`/products/${item.productId}`}>{item.name}</Link>
              {item.canBeBought ? (
                <StockText stock={stock} productId={item.productId} />
              ) : (
                <p className="stock stock-out">No longer sold. Please remove it.</p>
              )}
            </ProductLine>
            <QuantityPicker name={item.name} quantity={item.quantity} disabled={isBusy || !item.canBeBought}
              onChange={(quantity) => setQuantity.mutate({ productId: item.productId, quantity })} />
            <div className="cart-price">
              <strong>{formatPrice(item.price * item.quantity)}</strong>
              {item.quantity > 1 && <p className="quiet">{formatPrice(item.price)} each</p>}
            </div>
            <button type="button" className="cart-remove" aria-label={`Remove ${item.name}`} title="Remove" disabled={isBusy}
              onClick={() => removeItem.mutate(item.productId)}>
              <Icon name="close" />
            </button>
          </li>
        ))}
      </ul>
      <ErrorMessage error={setQuantity.error ?? removeItem.error} />
    </>
  );
}
