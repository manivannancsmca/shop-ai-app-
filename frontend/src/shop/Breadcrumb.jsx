import { Link } from "react-router";

/** @param {{links: {to: string, text: string}[], current: string}} props "current" is the page itself */
export function Breadcrumb({ links, current }) {
  return (
    <nav className="breadcrumb" aria-label="Where am I?">
      <ol>
        {links.map(({ to, text }) => (
          <li key={to}>
            <Link to={to}>{text}</Link>
          </li>
        ))}
        <li aria-current="page">{current}</li>
      </ol>
    </nav>
  );
}
