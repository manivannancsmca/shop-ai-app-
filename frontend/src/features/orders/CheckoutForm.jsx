import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useRef, useState } from "react";
import { Link, useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { CouponBox } from "./CouponBox.jsx";
import { useCoupon } from "./orderHooks.js";

/** The address and the order summary. "children" is the list of products in the cart. */
export function CheckoutForm({ cart, children }) {
  const { isSignedIn } = useAuth();
  const queryClient = useQueryClient();
  const navigate = useNavigate();

  const [couponCode, setCouponCode] = useState(null);
  const items = cart.items.map(({ productId, quantity }) => ({ productId, quantity }));
  const cartKey = JSON.stringify(items);
  // The last quote, if its total was different from the total in the cart. It only counts for the same cart
  const [newQuote, setNewQuote] = useState(null);
  const newTotal = newQuote?.cartKey === cartKey ? newQuote.total : null;
  const coupon = useCoupon(couponCode, items);
  // What the customer sees now
  const total = newTotal ?? coupon.data?.total ?? cart.total;
  // An order that we sent, but we do not know if it arrived. "requestKey" is what the customer wanted then
  const openOrder = useRef(null);

  const placeOrder = useMutation({
    mutationFn: async ({ address }) => {
      const quoteRequest = { items, address, couponCode: coupon.data?.code };
      const requestKey = JSON.stringify(quoteRequest);
      // With another cart, address or coupon, the old offer is wrong
      if (openOrder.current?.requestKey !== requestKey) {
        openOrder.current = null;
        // 1. The server checks the price and the stock, and makes an offer
        const quote = await request("POST", "/api/quotes", quoteRequest);

        // 2. Never order for a price that the customer has not seen
        if (quote.total !== total) {
          setNewQuote({ cartKey, total: quote.total });
          throw new Error(`The total is now ${formatPrice(quote.total)}. Click "Place order" again if this is fine.`);
        }
        openOrder.current = { requestKey, quoteId: quote.quoteId, key: crypto.randomUUID() };
      }

      // 3. Accept the offer. If the connection breaks here, the next click sends the same key,
      //    so the customer never gets two orders.
      const { quoteId, key } = openOrder.current;
      try {
        return await request("POST", "/api/orders", { quoteId }, { "Idempotency-Key": key });
      } catch (error) {
        if (error.status >= 400 && error.status < 500) {
          openOrder.current = null; // the server said no, so there is no order
        }
        throw error;
      }
    },
    onSuccess: (order) => {
      queryClient.setQueryData(["cart"], { items: [], total: 0 }); // cart-service does the same a moment later
      navigate(`/orders/${order.id}`);
    },
  });

  function submit(event) {
    event.preventDefault();
    placeOrder.mutate({ cartKey, address: Object.fromEntries(new FormData(event.target)) });
  }

  function changeCoupon(code) {
    setCouponCode(code);
    setNewQuote(null); // it was for the old coupon
    placeOrder.reset();
  }

  const pieces = cart.items.reduce((sum, item) => sum + item.quantity, 0);
  const canOrder = cart.items.every((item) => item.canBeBought) && !coupon.isFetching;
  const fieldError = (name) => placeOrder.error?.fieldErrors?.[`address.${name}`];

  return (
    <form className="checkout-layout" onSubmit={submit}>
      <div>
        {children}
        <section className="cart-step address-card">
          <h2>Delivery address</h2>
          {isSignedIn ? (
            <div className="address-fields">
              <Field label="Full name" name="fullName" autoComplete="name" maxLength={100} error={fieldError("fullName")} />
              <Field label="Mobile number" name="mobile" type="tel" autoComplete="tel-national" pattern="[0-9]{10}"
                title="10 digits" placeholder="10 digits" error={fieldError("mobile")} />
              <div className="wide">
                <Field label="House, street and area" name="street" autoComplete="street-address" maxLength={300}
                  error={fieldError("street")} />
              </div>
              <Field label="City" name="city" autoComplete="address-level2" maxLength={100} error={fieldError("city")} />
              <Field label="PIN code" name="pinCode" inputMode="numeric" autoComplete="postal-code" pattern="[0-9]{6}"
                title="6 digits" placeholder="6 digits" error={fieldError("pinCode")} />
            </div>
          ) : (
            <p className="quiet">Sign in first. Then you can enter your address here.</p>
          )}
        </section>
        <section className="cart-step">
          <h2>Payment</h2>
          <p className="payment-note">
            <Icon name="shield" /> You pay in the next step, on the payment provider's secure page. Kadai never sees
            your card.
          </p>
        </section>
      </div>
      <aside className="summary">
        <h2>Order summary</h2>
        {newTotal === null && ( // with a new total, the prices in the cart are old
          <p className="summary-line">
            <span>{pieces === 1 ? "1 piece" : `${pieces} pieces`}</span> <strong>{formatPrice(cart.total)}</strong>
          </p>
        )}
        <p className="summary-line">
          <span>Delivery</span> <strong>Free</strong>
        </p>
        {isSignedIn && <CouponBox coupon={coupon} onChange={changeCoupon} />}
        <p className="summary-line summary-total">
          <span>Total, tax included</span> <strong>{formatPrice(total)}</strong>
        </p>
        {placeOrder.variables?.cartKey === cartKey && <ErrorMessage error={placeOrder.error} />}
        {isSignedIn ? (
          <Button disabled={!canOrder || placeOrder.isPending}>Place order</Button>
        ) : (
          <Button as={Link} to="/sign-in" state={{ from: "/cart", message: "Sign in to place your order." }}>
            Sign in to order
          </Button>
        )}
        <p className="quiet">We check price and stock again when you place the order. Then you have 15 minutes to pay.</p>
      </aside>
    </form>
  );
}
