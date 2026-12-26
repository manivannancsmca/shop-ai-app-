import { Link } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatNumber } from "../../../shared/formatters.js";
import { Icon } from "../../../shop/Icon.jsx";
import { useWaitingWork } from "../waitingWork.js";

/** The work that waits. A line with work is dark, a line without work is grey. */
export function WaitingWork() {
  return (
    <section className="card">
      <h2>Needs you now</h2>
      <ul className="work-list">
        {useWaitingWork().map(({ text, icon, link, total, error }) => (
          <li key={text}>
            <Link to={link} className={total > 0 ? "work work-open" : "work"}>
              <Icon name={icon} />
              <span>{text}</span>
              <strong>{total === undefined ? "-" : formatNumber(total)}</strong>
            </Link>
            <ErrorMessage error={error} />
          </li>
        ))}
      </ul>
    </section>
  );
}
