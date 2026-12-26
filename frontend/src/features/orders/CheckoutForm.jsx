import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { Link, useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { CouponBox } from "./CouponBox.jsx";
import { DeliveryStep } from "./DeliveryStep.jsx";
import { useCoupon, useDeliveryTimes, useOrders } from "./orderHooks.js";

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
  const [pinCode, setPinCode] = useState(""); // the last whole one. It decides which delivery times there are
  const [delivery, setDelivery] = useState(null); // null: the normal delivery
  const deliveryTimes = useDeliveryTimes(isSignedIn ? pinCode : "");
  // An order that we sent, but we do not know if it arrived. "requestKey" is what the customer wanted then
  const openOrder = useRef(null);

  const placeOrder = useMutation({
    mutationFn: async ({ address }) => {
      const quoteRequest = { items, address, delivery, couponCode: coupon.data?.code };
      const requestKey = JSON.stringify(quoteRequest);
      // With another cart, address, delivery time or coupon, the old offer is wrong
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
    onError: (error) => {
      if (isDeliveryError(error)) {
        queryClient.invalidateQueries({ queryKey: ["delivery-times"] }); // show which times are still free
      }
    },
  });

  // Show what is wrong. On a phone, the button is always visible, but the error can be somewhere else on the page
  const form = useRef(null);
  const errorBox = useRef(null);
  useEffect(() => {
    if (placeOrder.error) {
      const wrongField = form.current.querySelector("[aria-invalid=true]");
      if (wrongField) {
        wrongField.focus();
      } else {
        errorBox.current.scrollIntoView({ block: "nearest" });
      }
    }
  }, [placeOrder.error]);

  function submit(event) {
    event.preventDefault();
    const { deliveryChoice, ...address } = Object.fromEntries(new FormData(event.target)); // the choice is in "delivery"
    placeOrder.mutate({ cartKey, address });
  }

  /** The chosen time stays. If it is not possible at the new place, DeliveryStep says so, and the customer decides. */
  function changePinCode(typed) {
    if (/^[0-9]{6}$/.test(typed) && typed !== pinCode) {
      setPinCode(typed);
      forgetDeliveryError();
    }
  }

  function changeDelivery(chosen) {
    setDelivery(chosen);
    forgetDeliveryError();
  }

  function forgetDeliveryError() {
    if (isDeliveryError(placeOrder.error)) {
      placeOrder.reset(); // the message was about the old time or the old place
    }
  }

  function changeCoupon(code) {
    setCouponCode(code);
    setNewQuote(null); // it was for the old coupon
    placeOrder.reset();
  }

  const pieces = cart.items.reduce((sum, item) => sum + item.quantity, 0);
  const canOrder = cart.items.every((item) => item.canBeBought) && !coupon.isFetching;
  const fieldError = (name) => placeOrder.error?.fieldErrors?.[`address.${name}`];

  const orderButton = isSignedIn ? (
    <Button disabled={!canOrder || placeOrder.isPending}>{placeOrder.isPending ? "One moment..." : "Place order"}</Button>
  ) : (
    <Button as={Link} to="/sign-in" state={{ from: "/cart", message: "Sign in to place your order." }}>
      Sign in to order
    </Button>
  );

  return (
    <form className="checkout-layout" ref={form} onSubmit={submit}>
      <div>
        {children}
        <section className="cart-step address-card">
          <div className="address-head">
            <h2>Delivery address</h2>
            {isSignedIn && <LastAddressButton form={form} onFill={(address) => changePinCode(address.pinCode)} />}
          </div>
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
                title="6 digits" placeholder="6 digits" onInput={(event) => changePinCode(event.target.value)}
                error={fieldError("pinCode")} />
            </div>
          ) : (
            <p className="payment-note">
              <Icon name="lock" /> Sign in first. Then you can enter your address here.
            </p>
          )}
        </section>
        {isSignedIn && (
          <DeliveryStep pinCode={pinCode} times={deliveryTimes} chosen={delivery} onChoose={changeDelivery}
            error={isDeliveryError(placeOrder.error) ? placeOrder.error.message : undefined} />
        )}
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
        <div className="order-error" ref={errorBox}>
          {placeOrder.variables?.cartKey === cartKey && <ErrorMessage error={placeOrder.error} />}
        </div>
        {orderButton}
        <p className="quiet">We check price and stock again when you place the order. Then you have 15 minutes to pay.</p>
      </aside>
      {/* Only on phones: the total and the button stay at the bottom of the screen */}
      <p className="order-bar">
        <span>
          Total <strong>{formatPrice(total)}</strong>
        </span>
        {orderButton}
      </p>
    </form>
  );
}

/** The chosen time is full, or not possible any more. */
function isDeliveryError(error) {
  return error?.code?.startsWith("DELIVERY_TIME_") ?? false;
}

/** Fills the form with the address of the newest order. The customer can still change it. */
function LastAddressButton({ form, onFill }) {
  const { data } = useOrders(0);
  const address = data?.orders[0]?.address;

  function fill() {
    const fields = form.current.elements;
    for (const [name, value] of Object.entries(address)) {
      if (fields[name]) {
        fields[name].value = value;
      }
    }
    onFill(address); // the browser tells nobody when a script changes a field
    fields.fullName.focus();
  }

  if (!address) {
    return null; // the first order, or the orders cannot be loaded
  }
  return (
    <Button type="button" variant="white" size="small" icon="home" onClick={fill}>
      Use my last address
    </Button>
  );
}
