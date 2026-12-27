import { useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { ProductLine } from "../../shared/ProductLine.jsx";
import { QuantityPicker } from "../../shared/QuantityPicker.jsx";
import { DeleteButton } from "../../shop/DeleteButton.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { SectionTitle } from "../../shop/SectionTitle.jsx";
import { useProductSearch, useStock } from "../catalogue/catalogueHooks.js";
import { ProductGrid } from "../catalogue/ProductGrid.jsx";
import { StockText } from "../catalogue/StockText.jsx";
import { CheckoutForm } from "../orders/CheckoutForm.jsx";
import { useCart, useRemoveItem, useSetQuantity } from "./cartHooks.js";

export function CartPage() {
  const { data: cart, error } = useCart();

  if (error) {
    return <ErrorMessage error={error} />;
  }
  if (!cart) {
    return <Loading shape="lines" />;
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
        <>
          <EmptyState icon="cart" text="Your cart is empty. Add something fresh!" to="/search" linkText="See all products" />
          <Suggestions />
        </>
      ) : (
        <CheckoutForm cart={cart}>
          <CartItems items={cart.items} />
        </CheckoutForm>
      )}
    </>
  );
}

const FIRST_ITEMS = 3; // of a long cart. So the address is not far down

function CartItems({ items }) {
  const [showsAll, setShowsAll] = useState(false);
  const stock = useStock(items.map((item) => item.productId));
  const setQuantity = useSetQuantity();
  const removeItem = useRemoveItem();
  const isBusy = setQuantity.isPending || removeItem.isPending;

  const isLong = items.length > FIRST_ITEMS + 1; // a button for only one more product is not worth it
  // A product with a problem is never hidden
  const hasProblem = (item) => !item.canBeBought || (stock && (stock.get(item.productId) ?? 0) < item.quantity);
  const shown = isLong && !showsAll ? items.filter((item, i) => i < FIRST_ITEMS || hasProblem(item)) : items;

  return (
    <section className="cart-step">
      <h2>Your products</h2>
      <ul className="cart-items">
        {shown.map((item) => (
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
            <DeleteButton className="cart-remove" label={`Remove ${item.name}`} disabled={isBusy}
              onClick={() => removeItem.mutate(item.productId)} />
          </li>
        ))}
      </ul>
      {isLong && (
        <button type="button" className="cart-more" aria-expanded={showsAll} onClick={() => setShowsAll(!showsAll)}>
          {showsAll ? "Show fewer products" : `Show all ${items.length} products`} <Icon name="down" />
        </button>
      )}
      <ErrorMessage error={setQuantity.error ?? removeItem.error} />
    </section>
  );
}

const SUGGESTIONS = 8; // one row, the same number as in .home-products in compact.css

/** For an empty cart: some products that can be bought now. If they cannot be loaded, there is nothing. */
function Suggestions() {
  const { data } = useProductSearch(new URLSearchParams({ size: "40" })); // the same as on the start page, so it is often there already
  const products = data?.products ?? [];
  const stock = useStock(products.map((product) => product.id));
  const inStock = products.filter((product) => stock?.get(product.id) > 0).slice(0, SUGGESTIONS);

  if (inStock.length === 0) {
    return null;
  }
  return (
    <section className="home-products">
      <SectionTitle title="In stock today" to="/search" linkText="See all products" />
      <ProductGrid products={inStock} stock={stock} />
    </section>
  );
}
