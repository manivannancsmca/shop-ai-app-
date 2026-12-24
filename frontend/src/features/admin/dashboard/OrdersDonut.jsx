import { formatNumber } from "../../../shared/formatters.js";
import { SectionTitle } from "../../../shop/SectionTitle.jsx";
import { groupStatuses, share } from "./reportMath.js";

const GAP = 0.6; // percent of the circle, a small white space between two parts

export function OrdersDonut({ statuses }) {
  const groups = groupStatuses(statuses);
  const total = groups.reduce((sum, group) => sum + group.count, 0);

  return (
    <section className="card">
      <SectionTitle title="Orders" to="/admin/orders" linkText="View all" />
      <div className="donut-box">
        <div className="donut">
          <Circle groups={groups.filter((group) => group.count > 0)} total={total} />
          <p>
            <strong>{formatNumber(total)}</strong> orders
          </p>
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
      </div>
    </section>
  );
}

/**
 * Each part is a full circle of which we draw only a piece. pathLength="100" makes the numbers percent:
 * strokeDasharray "25 75" draws 25% and leaves 75% empty, strokeDashoffset turns the piece to its place.
 */
function Circle({ groups, total }) {
  let start = 0;
  const parts = groups.map(({ title, color, count }) => {
    const length = (count / total) * 100;
    const part = { title, color, length: groups.length === 1 ? 100 : Math.max(length - GAP, 0.4), start };
    start += length;
    return part;
  });
  return (
    <svg viewBox="0 0 160 160" aria-hidden="true">
      <circle className="donut-empty" cx="80" cy="80" r="66" />
      {parts.map(({ title, color, length, start }) => (
        <circle key={title} cx="80" cy="80" r="66" pathLength="100" stroke={color}
          strokeDasharray={`${length} ${100 - length}`} strokeDashoffset={-start}>
          <title>{title}</title>
        </circle>
      ))}
    </svg>
  );
}
