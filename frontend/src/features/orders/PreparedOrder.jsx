import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link, useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { request } from "../../shared/httpClient.js";
import { Button } from "../../shop/Button.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { OrderItems } from "./OrderParts.jsx";

/**
 * An order that the assistant prepared. Everything on this card comes from order-service, and nothing
 * from the text of the AI. Only this button places the order.
 */
export function PreparedOrder({ quoteId }) {
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const quoteKey = ["quotes", quoteId];

  const { data: quote, error } = useQuery({
    queryKey: quoteKey,
    queryFn: () => request("GET", `/api/quotes/${encodeURIComponent(quoteId)}`),
    staleTime: Infinity, // an offer never changes
    gcTime: Infinity,
  });

  const placeOrder = useMutation({
    // One offer can become only one order. So its id is a good key, also after a second click
    mutationFn: () => request("POST", "/api/orders", { quoteId }, { "Idempotency-Key": `quote-${quoteId}` }),
    onSuccess: (order) => {
      // The customer can come back to the chat. Then the card must not offer the button again
      queryClient.setQueryData(quoteKey, { ...quote, orderId: order.id });
      queryClient.invalidateQueries({ queryKey: ["cart"] });
      queryClient.invalidateQueries({ queryKey: ["orders"] });
      navigate(`/orders/${order.id}`);
    },
  });

  if (error) {
    return <ErrorMessage error={error} />;
  }
  if (!quote) {
    return <Loading />;
  }
  return (
    <section className="prepared-order" aria-label="Prepared order">
      <OrderItems order={quote} />
      {quote.orderId ? (
        <p>
          You placed this order. <Link to={`/orders/${quote.orderId}`}>Open the order</Link>
        </p>
      ) : (
        <>
          <p className="quiet">
            This price is valid until {formatDateTime(quote.expiresAt)}. For another address or a delivery time, use
            the{" "}
            <Link to={`/products/${quote.items[0].productId}`}>product page</Link> and the cart.
          </p>
          <ErrorMessage error={placeOrder.error} />
          <Button disabled={placeOrder.isPending} onClick={() => placeOrder.mutate()}>
            Place order
          </Button>
        </>
      )}
    </section>
  );
}
