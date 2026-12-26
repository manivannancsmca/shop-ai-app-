import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";

/** One detail of the customer with a button to change it. The children (a form or a message) are below it. */
export function DetailRow({ icon, label, value, buttonText, isOpen, onOpen, children }) {
  return (
    <li className="detail-row">
      <Icon name={icon} />
      <div className="detail-text">
        <h3>{label}</h3>
        <p>{value}</p>
      </div>
      {!isOpen && (
        <Button type="button" variant="white" size="small" aria-label={buttonText} onClick={onOpen}>
          Change
        </Button>
      )}
      <div className="detail-more">{children}</div>
    </li>
  );
}
