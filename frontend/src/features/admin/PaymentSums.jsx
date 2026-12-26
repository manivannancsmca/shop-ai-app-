import { formatPrice } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";

/**
 * The sums of all payments that the list finds, also of the other pages.
 * @param {{filter: URLSearchParams, isRefundOpen: boolean}} props filter: the same as for the list, the page does not matter.
 *   isRefundOpen: a refund will be done soon, so the sums will change
 */
export function PaymentSums({ filter, isRefundOpen }) {
  const params = new URLSearchParams(filter);
  params.delete("page"); // the sums are the same on every page
  params.delete("size");
  const { data: sums } = useAdminList("/api/admin/payments/sums", params, () => isRefundOpen);

  // Without a payment there is nothing to say. After an error, the list still works
  if (!sums || sums.paid === 0) {
    return null;
  }
  return (
    <dl className="payment-sums">
      <div>
        <dt>Paid</dt>
        <dd>{formatPrice(sums.paid)}</dd>
      </div>
      <div>
        <dt>Refunded</dt>
        <dd>{formatPrice(sums.refunded)}</dd>
      </div>
      <div>
        <dt>Left for the shop</dt>
        <dd>{formatPrice(sums.paid - sums.refunded)}</dd>
      </div>
    </dl>
  );
}
