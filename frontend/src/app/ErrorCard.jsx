import { Small } from "../shared/productDrawings.jsx";
import { Icon } from "../shop/Icon.jsx";
import { Logo } from "../shop/Logo.jsx";

const MAX_LINKS = 4; // one row on a computer, two on a phone

/**
 * What happened, a picture, one button (children), and links to other pages.
 * "as" is <Link>, or "a" if the browser has to load everything again.
 * @param {{links: {to: string, icon: string, title: string, text: string}[]}} props
 */
export function ErrorCard({ title, text, picture, links, as: LinkTag, children }) {
  return (
    <>
      <div className="error-card">
        <div role="alert">
          <h1>{title}</h1>
          <p className="quiet">{text}</p>
        </div>
        {children}
        {picture}
      </div>
      <nav aria-label="Other pages">
        <ul className="error-links">
          {links.slice(0, MAX_LINKS).map((link) => (
            <li key={link.to}>
              <LinkTag {...(LinkTag === "a" ? { href: link.to } : { to: link.to })}>
                <Icon name={link.icon} />
                <span>
                  {link.title} <small>{link.text}</small>
                </span>
              </LinkTag>
            </li>
          ))}
        </ul>
      </nav>
    </>
  );
}

/** For the pages without a Layout: only the logo, and it works without any data. */
export function ErrorHead() {
  return (
    <header className="error-head">
      <div className="bar">
        <Logo />
      </div>
    </header>
  );
}

/** The bag of the start page, but it fell over. */
export function SpilledBag() {
  return (
    <svg className="error-picture" viewBox="0 0 400 220" aria-hidden="true">
      <ellipse cx="200" cy="198" rx="180" ry="12" fill="var(--primary-dark)" opacity="0.12" />
      <path d="M34 80 L184 68 V198 H34 z" fill="#d9ad77" />
      <path d="M34 172 H184 V198 H34 z" fill="#c49560" />
      <ellipse cx="184" cy="133" rx="20" ry="65" fill="#8f6636" />
      <text x="90" y="142" fill="#14602a" fontSize="28" fontWeight="800" textAnchor="middle" transform="rotate(-4 90 142)">
        Kadai
      </text>
      <Small name="broccoli" x={196} y={120} size={0.8} />
      <Small name="tomato" x={246} y={156} size={0.6} />
      <Small name="orange" x={294} y={150} size={0.65} />
      <Small name="apple" x={344} y={156} size={0.55} />
    </svg>
  );
}

/** "404", and the 0 is a slice of an orange. */
export function Fruit404() {
  return (
    <svg className="error-picture" viewBox="0 0 400 220" aria-hidden="true">
      <ellipse cx="200" cy="198" rx="180" ry="12" fill="var(--primary-dark)" opacity="0.12" />
      <g fill="var(--primary)" fontSize="190" fontWeight="800" textAnchor="middle">
        <text x="80" y="195">4</text>
        <text x="322" y="195">4</text>
      </g>
      <circle cx="201" cy="128" r="66" fill="#f58b1f" />
      <circle cx="201" cy="128" r="57" fill="#fff0d6" />
      <circle cx="201" cy="128" r="51" fill="#ffab40" />
      <path d="M201 77 V179 M150 128 H252 M165 92 L237 164 M237 92 L165 164" stroke="#fff0d6" strokeWidth="6" />
      <path d="M203 64 C208 40 232 34 248 40 C242 58 222 66 203 64 z" fill="var(--primary-bright)" />
    </svg>
  );
}
