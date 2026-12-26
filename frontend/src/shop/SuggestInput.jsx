import { useId, useState } from "react";
import { Icon } from "./Icon.jsx";
import { splitTyped } from "./typedLetters.js";

/**
 * A search input with a list of suggestions under it. The form around it needs "position: relative".
 * Mouse, touch, arrow keys, Enter and Escape work. Screen readers know this pattern as "combobox".
 * @param {{text: string, onTextChange: (text: string) => void, onChoose: (suggestion: object) => void,
 *   suggestions: {text: string, icon: string, note?: string}[]}} props
 *   note: a small word at the end of the row, for example "Category". All other props go to the input.
 */
export function SuggestInput({ text, onTextChange, suggestions, onChoose, ...input }) {
  const listId = useId();
  const [isOpen, setIsOpen] = useState(false);
  const [position, setPosition] = useState(-1); // the row of the arrow keys. -1 = still in the input
  const isShown = isOpen && suggestions.length > 0;
  const active = isShown ? suggestions[position] : undefined;

  function close() {
    setIsOpen(false);
    setPosition(-1);
  }

  function choose(suggestion) {
    close();
    document.activeElement.blur(); // a phone hides its keyboard, so the customer sees the results
    onChoose(suggestion);
  }

  function handleKey(event) {
    if (event.nativeEvent.isComposing) {
      return; // for example in Hindi: these keys still choose the letters
    }
    if (event.key === "ArrowDown" || event.key === "ArrowUp") {
      event.preventDefault(); // the cursor would jump
      if (!isShown) {
        setIsOpen(true);
        return;
      }
      const next = position + (event.key === "ArrowDown" ? 1 : -1);
      // After the last row comes the input again, and before the input comes the last row
      setPosition(next >= suggestions.length ? -1 : next < -1 ? suggestions.length - 1 : next);
    } else if (event.key === "Enter") {
      if (active) {
        event.preventDefault(); // do not send the form
        choose(active);
      } else {
        close();
      }
    } else if (event.key === "Escape" && isShown) {
      event.preventDefault(); // the browser would delete the text
      close();
    }
  }

  function handleBlur() {
    if (active) onTextChange(active.text); // the input already shows this text
    close();
  }

  return (
    <>
      <input {...input} type="search" name="q" autoComplete="off" value={active ? active.text : text}
        role="combobox" aria-autocomplete="list" aria-expanded={isShown} aria-controls={listId}
        aria-activedescendant={active && `${listId}-${position}`}
        onChange={(event) => {
          onTextChange(event.target.value);
          setIsOpen(true);
          setPosition(-1);
        }}
        onClick={() => setIsOpen(true)} onKeyDown={handleKey} onBlur={handleBlur} />
      {/* preventDefault: the input keeps the focus, so the list is still open when the click comes */}
      <ul id={listId} className="suggestions" role="listbox" aria-label="Suggestions" hidden={!isShown}
        onMouseDown={(event) => event.preventDefault()}>
        {suggestions.map((suggestion, index) => (
          <li key={`${suggestion.note} ${suggestion.text}`} id={`${listId}-${index}`} role="option"
            aria-selected={suggestion === active} onClick={() => choose(suggestion)}>
            <Icon name={suggestion.icon} />
            <span>
              {splitTyped(suggestion.text, text).map(([part, isTyped], partIndex) =>
                isTyped ? <b key={partIndex}>{part}</b> : part)}
            </span>
            {suggestion.note && <small>{suggestion.note}</small>}
          </li>
        ))}
      </ul>
      <span className="visually-hidden" role="status">
        {isShown && `${suggestions.length} ${suggestions.length === 1 ? "suggestion" : "suggestions"}`}
      </span>
    </>
  );
}
