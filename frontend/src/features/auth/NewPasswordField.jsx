import { useState } from "react";
import { PasswordField } from "./PasswordField.jsx";

const MIN_LENGTH = 10; // the server has the same rule

/** For choosing a password. A bar shows how many characters are missing. */
export function NewPasswordField({ error, ...props }) {
  const [length, setLength] = useState(0);
  const isLong = length >= MIN_LENGTH;
  // After an error, <Field> connects the error text to the input
  const describedBy = error ? {} : { "aria-describedby": "password-rule" };

  return (
    <div className="new-password">
      <PasswordField autoComplete="new-password" minLength={MIN_LENGTH} maxLength={72} error={error}
        onChange={(event) => setLength(event.target.value.length)} {...describedBy} {...props} />
      <progress className={isLong ? "" : "too-short"} max={MIN_LENGTH} value={Math.min(length, MIN_LENGTH)} aria-hidden="true" />
      <p id="password-rule" className={isLong ? "password-good" : "quiet"}>
        {length === 0 && `Use ${MIN_LENGTH} characters or more.`}
        {length > 0 && !isLong && `${length} of ${MIN_LENGTH} characters`}
        {isLong && "Your password is long enough."}
      </p>
    </div>
  );
}
