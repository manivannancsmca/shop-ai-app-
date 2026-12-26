import { useEffect, useState } from "react";
import { Icon } from "./Icon.jsx";

/** A round button in the corner. It is there only after the customer has scrolled down. */
export function ScrollToTop() {
  const [isVisible, setIsVisible] = useState(false);

  useEffect(() => {
    function checkPosition() {
      setIsVisible(window.scrollY > 400);
    }
    window.addEventListener("scroll", checkPosition);
    return () => window.removeEventListener("scroll", checkPosition);
  }, []);

  function goToTop() {
    // Some people get dizzy from moving pages, and switch this off in their system
    const isCalm = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    window.scrollTo({ top: 0, behavior: isCalm ? "instant" : "smooth" });
    // The button disappears, so the keyboard continues at the start of the page
    document.getElementById("content").focus({ preventScroll: true });
  }

  if (!isVisible) {
    return null;
  }
  return (
    <button type="button" className="scroll-top" aria-label="Back to top" title="Back to top" onClick={goToTop}>
      <Icon name="up" />
    </button>
  );
}
