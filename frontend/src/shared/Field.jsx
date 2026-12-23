import { useId } from "react";

/**
 * A label, an input and its error text. Other properties (type, name, ...) go to the input.
 * as="select" or as="textarea" makes another kind of input.
 */
export function Field({ label, error, as: Input = "input", ...inputProps }) {
  const id = useId();
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <Input id={id} required aria-invalid={Boolean(error)} aria-describedby={error && `${id}-error`} {...inputProps} />
      {error && (
        <p id={`${id}-error`} className="error-text">
          {error}
        </p>
      )}
    </div>
  );
}
