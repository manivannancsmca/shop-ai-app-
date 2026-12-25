import { useEffect, useRef } from "react";

/**
 * A small window over the page. <dialog> is a part of HTML: the browser keeps the focus inside, and Escape closes it.
 * @param {{title: string, onClose: () => void, children: (close: () => void) => any}} props
 */
export function Window({ title, onClose, children }) {
  const dialog = useRef(null);

  useEffect(() => {
    if (!dialog.current.open) dialog.current.showModal();
  }, []);

  return (
    <dialog ref={dialog} aria-label={title} onClose={onClose}>
      <h2>{title}</h2>
      {children(() => dialog.current?.close())}
    </dialog>
  );
}
