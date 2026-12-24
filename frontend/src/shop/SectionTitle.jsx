import { Link } from "react-router";
import { Icon } from "./Icon.jsx";

/** The title of a part of a page, with a link to see more. */
export function SectionTitle({ title, to, linkText }) {
  return (
    <div className="section-title">
      <h2>{title}</h2>
      {to && (
        <Link className="more-link" to={to}>
          {linkText} <Icon name="arrow" />
        </Link>
      )}
    </div>
  );
}
