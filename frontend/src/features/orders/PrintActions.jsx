import { Link } from "react-router";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";

/** The line above a page for paper. It is not on the paper itself (see print.css). */
export function PrintActions({ orderId }) {
  return (
    <div className="print-actions">
      <Button icon="document" onClick={() => window.print()}>
        Print or save as PDF
      </Button>
      <Link className="more-link" to={`/orders/${orderId}`}>
        Back to the order <Icon name="arrow" />
      </Link>
    </div>
  );
}
