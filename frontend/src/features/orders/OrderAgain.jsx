import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Button } from "../../shop/Button.jsx";
import { useOrderAgain } from "./orderHooks.js";

/** Puts the products of an old order into the cart. The customer pays the prices of today. */
export function OrderAgain({ order }) {
  const orderAgain = useOrderAgain(order);

  return (
    <>
      <Button icon="cart" onClick={() => orderAgain.mutate()} disabled={orderAgain.isPending}>
        Order again
      </Button>
      <ErrorMessage error={orderAgain.error} />
      <div className="order-again-result" role="status">
        {orderAgain.data ? (
          <Result {...orderAgain.data} total={order.items.length} />
        ) : (
          <p className="quiet">Puts these products into your cart, at the prices of today.</p>
        )}
      </div>
    </>
  );
}

/** @param {{ inCart: number, total: number, notes: string[] }} props how many products of the order are in the cart now */
function Result({ inCart, total, notes }) {
  return (
    <>
      <p>
        {inCart === total ? "All products are" : `${inCart} of ${total} products are`} in your cart now.{" "}
        {inCart > 0 && <Link to="/cart">Open the cart</Link>}
      </p>
      {notes.map((note) => (
        <p key={note} className="quiet">
          {note}
        </p>
      ))}
    </>
  );
}
