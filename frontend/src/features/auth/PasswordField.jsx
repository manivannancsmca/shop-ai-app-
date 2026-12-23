import { useState } from "react";
import { Field } from "../../shared/Field.jsx";

export function PasswordField({ label = "Password", ...props }) {
  const [isVisible, setIsVisible] = useState(false);
  return (
    <div className="password-field">
      <Field label={label} type={isVisible ? "text" : "password"} {...props} />
      <button type="button" className="show-button" aria-pressed={isVisible} onClick={() => setIsVisible(!isVisible)}>
        {isVisible ? "Hide" : "Show"}
      </button>
    </div>
  );
}
