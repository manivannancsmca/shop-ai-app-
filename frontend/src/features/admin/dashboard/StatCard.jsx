import { Icon } from "../../../shop/Icon.jsx";
import { Growth } from "./Growth.jsx";
import { Sparkline } from "./Sparkline.jsx";

/** One big number. "values" has one number for each day, for the small line. */
export function StatCard({ title, icon, text, now, before, values }) {
  return (
    <li className="card">
      <h2>
        <Icon name={icon} />
        {title}
      </h2>
      <strong>{text}</strong>
      <div className="stat-change">
        <Growth now={now} before={before} />
        <Sparkline values={values} />
      </div>
    </li>
  );
}
