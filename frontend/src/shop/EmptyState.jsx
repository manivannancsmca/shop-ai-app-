import { Link } from "react-router";
import { Button } from "./Button.jsx";
import { Icon } from "./Icon.jsx";

/** For an empty list. "to" and "linkText" show the customer where to go next. */
export function EmptyState({ icon, text, to, linkText }) {
  return (
    <div className="empty-state">
      <Icon name={icon} />
      <p>{text}</p>
      {to && (
        <Button as={Link} to={to}>
          {linkText}
        </Button>
      )}
    </div>
  );
}
