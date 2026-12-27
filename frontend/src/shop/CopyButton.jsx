import { useEffect, useState } from "react";
import { Icon } from "./Icon.jsx";

/**
 * Copies a text. For 2 seconds, the button says if it worked.
 * @param {{name: string, onlyIcon?: boolean, getText: () => string}} props
 *   name: for example "Copy answer". getText: a function, because the text can change until the click
 */
export function CopyButton({ name, onlyIcon = false, getText }) {
  const [result, setResult] = useState(null); // "Copied" or "Could not copy"

  useEffect(() => {
    if (!result) return undefined;
    const timer = setTimeout(() => setResult(null), 2000);
    return () => clearTimeout(timer);
  }, [result]);

  async function copy() {
    try {
      await navigator.clipboard.writeText(getText());
      setResult("Copied");
    } catch {
      setResult("Could not copy"); // the browser does not allow it, or the website is open without HTTPS
    }
  }

  // An error is always a visible text, because there is no icon that explains it
  const isTextHidden = onlyIcon && result !== "Could not copy";
  return (
    <button type="button" className={result === "Copied" ? "copy-button copied" : "copy-button"}
      title={onlyIcon ? name : undefined} onClick={copy}>
      <Icon name={result === "Copied" ? "check" : "copy"} />
      <span className={isTextHidden ? "visually-hidden" : undefined}>{result ?? name}</span>
    </button>
  );
}
