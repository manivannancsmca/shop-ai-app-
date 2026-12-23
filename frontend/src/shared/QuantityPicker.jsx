/** The - 1 + buttons. A customer can buy 1 to 10 of each product. */
export function QuantityPicker({ quantity, onChange, disabled, name }) {
  return (
    <div className="quantity" role="group" aria-label={`Quantity of ${name}`}>
      <button type="button" aria-label="Less" disabled={disabled || quantity <= 1} onClick={() => onChange(quantity - 1)}>
        −
      </button>
      <output>{quantity}</output>
      <button type="button" aria-label="More" disabled={disabled || quantity >= 10} onClick={() => onChange(quantity + 1)}>
        +
      </button>
    </div>
  );
}
