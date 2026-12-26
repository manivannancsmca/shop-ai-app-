import { useEffect, useRef, useState } from "react";
import { Icon } from "../../shop/Icon.jsx";

/**
 * A window that slides in from the right, over the page. <dialog> is a part of HTML: the browser keeps the focus inside.
 * Escape, the cross and a click next to the panel close it. With unsaved texts, we ask first.
 * The field with "data-focus" gets the focus, otherwise the cross.
 * @param {{label: string, isNarrow?: boolean, isWide?: boolean, onClosed: () => void,
 *   children: (close: () => void) => any}} props
 *   onClosed: called after the panel has moved out of the window
 */
export function SidePanel({ label, isNarrow, isWide, onClosed, children }) {
  const dialog = useRef(null);
  const [isClosing, setIsClosing] = useState(false);

  useEffect(() => {
    if (!dialog.current.open) dialog.current.showModal();
    (dialog.current.querySelector("[data-focus]") ?? dialog.current.querySelector(".panel-head > button"))?.focus();
  }, []);

  // The new product takes the place of its form, and the button with the focus is gone
  useEffect(() => {
    if (!dialog.current.contains(document.activeElement)) dialog.current.querySelector(".panel-head > button").focus();
  }, [label]);

  useEffect(() => {
    if (!isClosing) return;
    const panel = dialog.current;
    Promise.allSettled(panel.getAnimations().map((animation) => animation.finished)).then(() => panel.close());
  }, [isClosing]);

  function close() {
    const hasUnsaved = dialog.current.querySelector("form[data-unsaved]");
    if (!hasUnsaved || window.confirm("Close without saving? Your changes will be lost.")) {
      setIsClosing(true);
    }
  }

  /** The browser lets us stop its own Escape only sometimes, and then the texts would be lost. So we do it ourselves. */
  function pressKey(event) {
    if (event.key === "Escape" && !event.target.closest("option, .calendar")) { // there, it closes only the list
      event.preventDefault();
      close();
    }
  }

  /** The back button of an Android phone. */
  function cancel(event) {
    if (event.target === dialog.current) { // a file window also sends "cancel"
      event.preventDefault();
      close();
    }
  }

  const className = `side-panel${isNarrow ? " narrow" : ""}${isWide ? " wide" : ""}${isClosing ? " closing" : ""}`;
  return (
    <dialog ref={dialog} className={className} aria-label={label} onCancel={cancel} onClose={onClosed}
      onKeyDown={pressKey} onPointerDown={(event) => event.target === dialog.current && close()}>
      <div className="panel">{children(close)}</div>
    </dialog>
  );
}

/** The top of the panel. It stays there while the rest scrolls. */
export function PanelHead({ title, close, children }) {
  return (
    <header className="panel-head">
      <div>
        <h2>{title}</h2>
        {children}
      </div>
      <button type="button" className="clear-button" aria-label="Close" onClick={close}>
        <Icon name="close" />
      </button>
    </header>
  );
}

/** For onInput of a form: the panel asks before it closes. */
export function markUnsaved(event) {
  event.currentTarget.dataset.unsaved = "yes";
}

/** Call it when the server has saved the form. */
export function markSaved(form) {
  delete form.dataset.unsaved;
}
