import { useState } from "react";
import { formatNumber } from "../../../shared/formatters.js";
import { SectionTitle } from "../../../shop/SectionTitle.jsx";
import { findRingParts, groupStatuses, share } from "./reportMath.js";

/** A ring with a part for each group of statuses. Point at a part, or at its line in the list, to see its share. */
export function OrderRing({ statuses }) {
  const [pointed, setPointed] = useState(null); // the title of a group, or null
  const groups = groupStatuses(statuses);
  const total = groups.reduce((sum, group) => sum + group.count, 0);
  const pointedGroup = groups.find((group) => group.title === pointed);

  return (
    <section className="card">
      <SectionTitle title="Order status" to="/admin/orders" linkText="View all" />
      {total === 0 && <p className="quiet">There are no orders in this time.</p>}
      {total > 0 && (
        <div className="ring-box" onPointerLeave={() => setPointed(null)}>
          {/* aria-hidden: a screen reader reads the list, it has the same numbers */}
          <div className="ring" aria-hidden="true">
            <svg viewBox="0 0 120 120">
              {findRingParts(groups).map(({ title, color, path, start, size }) => (
                // pathLength="1": for the animation, every part has the length 1
                <path key={title} d={path} pathLength="1" stroke={color} className={pointed && pointed !== title ? "pale" : undefined}
                  style={{ "--start": start, "--size": size }}
                  onPointerEnter={() => setPointed(title)} onPointerDown={() => setPointed(title)} />
              ))}
            </svg>
            <p>
              <strong>{pointedGroup ? `${share(pointedGroup.count, total)}%` : formatNumber(total)}</strong>
              {pointed ?? (total === 1 ? "order" : "orders")}
            </p>
          </div>
          <ul className="legend">
            {groups.map(({ title, color, count }) => (
              <li key={title} className={pointed && pointed !== title ? "pale" : undefined} onPointerEnter={() => setPointed(title)}>
                <span className="dot" style={{ background: color }} />
                <span>{title}</span>
                <strong>{formatNumber(count)}</strong>
                <span className="quiet">{share(count, total)}%</span>
              </li>
            ))}
          </ul>
        </div>
      )}
    </section>
  );
}
