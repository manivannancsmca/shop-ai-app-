import { Link } from "react-router";

/** Only the drawing: two leaves and a dot. It is also the face of the assistant "Ask Kadai". */
export function LogoMark() {
  return (
    <svg viewBox="0 0 40 40" aria-hidden="true">
      <path d="M19 36C19 22 12 14 3 12c0 12 5 20 16 24z" fill="var(--primary)" />
      <path d="M21 36c0-16 5-26 16-30 1 15-4 26-16 30z" fill="var(--primary-bright)" />
      <circle cx="17" cy="8" r="4" fill="var(--accent)" />
    </svg>
  );
}

export function Logo() {
  return (
    <Link className="logo" to="/" aria-label="Kadai, start page">
      <LogoMark />
      <span>
        Kadai
        <small>Good food. Happier you.</small>
      </span>
    </Link>
  );
}
