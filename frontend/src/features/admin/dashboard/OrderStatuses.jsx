import { formatNumber } from "../../../shared/formatters.js";
import { SectionTitle } from "../../../shop/SectionTitle.jsx";
import { groupStatuses, share } from "./reportMath.js";

/** One line with a part for each group of statuses, and the numbers below it. */
export function OrderStatuses({ statuses }) {
  const groups = groupStatuses(statuses);
  const total = groups.reduce((sum, group) => sum + group.count, 0);

  return (
    <section className="card">
      <SectionTitle title={`${formatNumber(total)} ${total === 1 ? "order" : "orders"}`} to="/admin/orders" linkText="View all" />
      <div className="status-line" aria-hidden="true">
        {groups.filter(({ count }) => count > 0).map(({ title, color, count }) => (
          <span key={title} title={title} style={{ flexGrow: count, background: color }} />
        ))}
      </div>
      <ul className="legend">
        {groups.map(({ title, color, count }) => (
          <li key={title}>
            <span className="dot" style={{ background: color }} />
            <span>{title}</span>
            <strong>{formatNumber(count)}</strong>
            <span className="quiet">{share(count, total)}%</span>
          </li>
        ))}
      </ul>
    </section>
  );
}
