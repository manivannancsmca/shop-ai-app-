import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { Button } from "../../shop/Button.jsx";
import { DeleteButton } from "../../shop/DeleteButton.jsx";
import { Icon } from "../../shop/Icon.jsx";

/**
 * The field for a coupon code. This is not a <form>, because it is inside the form of the checkout.
 * @param {object} coupon the answer of useCoupon
 * @param {(code: string | null) => void} onChange
 */
export function CouponBox({ coupon, onChange }) {
  const [text, setText] = useState("");

  function apply() {
    if (text.trim()) {
      onChange(text.trim().toUpperCase());
    }
  }

  function handleKey(event) {
    if (event.key === "Enter") {
      event.preventDefault(); // Enter would place the order
      apply();
    }
  }

  if (coupon.data) {
    return (
      <>
        <p className="summary-line" role="status">
          <span>
            Coupon {coupon.data.code}, {coupon.data.percent ? `${coupon.data.percent}%` : formatPrice(coupon.data.amount)} off
            {coupon.data.category && ` ${coupon.data.category}`}
          </span>
          <strong>-{formatPrice(coupon.data.discount)}</strong>
        </p>
        <p>
          <DeleteButton onClick={() => onChange(null)}>Remove coupon</DeleteButton>
        </p>
      </>
    );
  }
  return (
    <>
      <div className="coupon-field">
        <Field label="Coupon code" value={text} onChange={(event) => setText(event.target.value)} onKeyDown={handleKey}
          maxLength={20} autoComplete="off" required={false} placeholder="Enter your code" />
        <Icon name="coupon" />
        <Button type="button" disabled={coupon.isFetching} onClick={apply}>
          Apply
        </Button>
      </div>
      <ErrorMessage error={coupon.error} />
    </>
  );
}
