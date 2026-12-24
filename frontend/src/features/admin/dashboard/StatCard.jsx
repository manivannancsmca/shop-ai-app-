import { Icon } from "../../../shop/Icon.jsx";
import { Growth } from "./Growth.jsx";
import { Sparkline } from "./Sparkline.jsx";

/** One big number. "values" has one number for each day, for the small line. */
export function StatCard({ title, icon, text, now, before, values }) {
  return (
    <li className="card stat-card">
      <span className="stat-icon">
        <Icon name={icon} />
      </span>
      <div>
        <h2>{title}</h2>
        <strong>{text}</strong>
      </div>
      <div className="stat-change">
        <p>
          <Growth now={now} before={before} />
        </p>
        <Sparkline values={values} />
      </div>
    </li>
  );
}
