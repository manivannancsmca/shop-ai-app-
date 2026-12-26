import { useEffect, useRef, useState } from "react";
import { Icon } from "../../shop/Icon.jsx";

/**
 * Searches while the admin types. We wait for a short pause, so there is not one call for every letter.
 * @param {{name: string, placeholder: string, text: string, onSearch: (text: string) => void,
 *   onEnter?: (text: string) => boolean}} props onEnter can do something else when the admin presses Enter,
 *   for example open an order. Then it returns true, and there is no search
 */
export function ListSearch({ name, placeholder, text, onSearch, onEnter }) {
  const timer = useRef(null);
  const input = useRef(null);
  const [typed, setTyped] = useState(text);
  const [lastText, setLastText] = useState(text);

  // The address changed, for example with the back button. While somebody types, both are the same.
  if (text !== lastText) {
    setLastText(text);
    if (text !== typed.trim()) setTyped(text);
  }
  useEffect(() => () => clearTimeout(timer.current), []);

  function type(event) {
    const value = event.target.value;
    setTyped(value);
    clearTimeout(timer.current);
    timer.current = setTimeout(() => onSearch(value.trim()), 250);
  }

  function clear() {
    clearTimeout(timer.current);
    setTyped("");
    onSearch("");
    input.current.focus(); // the button goes away
  }

  function submit(event) {
    event.preventDefault();
    clearTimeout(timer.current);
    if (!onEnter?.(typed.trim())) {
      onSearch(typed.trim());
    }
  }

  return (
    <form className="list-search" role="search" aria-label={name} onSubmit={submit}>
      <Icon name="search" />
      <input ref={input} type="search" value={typed} onChange={type} maxLength={100} autoComplete="off"
        aria-label={`Search ${name.toLowerCase()}`} placeholder={placeholder} title={placeholder} />
      {typed && (
        <button type="button" className="clear-button" aria-label="Clear the search" onClick={clear}>
          <Icon name="close" />
        </button>
      )}
    </form>
  );
}
