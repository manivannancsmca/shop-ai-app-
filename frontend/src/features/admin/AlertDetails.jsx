import { Link } from "react-router";
import { formatDateTime } from "../../shared/formatters.js";
import { AlertStatus } from "./AlertStatus.jsx";
import { PanelHead } from "./SidePanel.jsx";

/** One problem in the side panel, with all of its text and the way to the page that helps. */
export function AlertDetails({ alert, close }) {
  const hasOtherPage = alert.page !== "/admin/alerts"; // for some problems no page of the admin area can help
  return (
    <>
      <PanelHead title={alert.title} close={close}>
        <p className="quiet">
          <AlertStatus alert={alert} />
          <span>Started {formatDateTime(alert.startedAt)}</span>
          {alert.endedAt && <span>Solved {formatDateTime(alert.endedAt)}</span>}
        </p>
      </PanelHead>
      <div className="panel-body">
        <section className="panel-box text-box">
          <h3>What happened</h3>
          <p className="review-text">{alert.text}</p>
        </section>
        <p className="quiet ai-note">
          {alert.endedAt
            ? "This problem is gone. You do not need to do anything."
            : "When the problem is gone, the shop marks it as solved by itself."}
        </p>
      </div>
      <footer className="panel-foot">
        <button type="button" className="button button-white" onClick={close}>
          Close
        </button>
        {hasOtherPage && (
          <Link className="button" to={alert.page}>
            Open the page that helps
          </Link>
        )}
      </footer>
    </>
  );
}
