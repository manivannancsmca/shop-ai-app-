import { useEffect, useRef, useState } from "react";
import { formatNumber, formatPrice } from "../../../shared/formatters.js";
import { findTicks } from "./reportMath.js";
import { formatDay, formatDays, formatShortPrice } from "./texts.js";

const SPACE = { top: 12, right: 24, bottom: 28, left: 56 }; // for the texts around the chart

/**
 * A line of the revenue. Point at it, or use the arrow keys, to read one point.
 * @param {{groups: {from: string, to: string, revenue: number, orders: number}[], height?: number}} props
 *   groups: see groupDays. height: in pixels
 */
export function RevenueChart({ groups, height = 165 }) {
  const box = useRef(null);
  const width = useWidth(box);
  const [selected, setSelected] = useState(null); // the position in the list, or null
  const last = groups.length - 1;
  const ticks = findTicks(Math.max(...groups.map((group) => group.revenue)));

  // From a value to a place in the picture. In SVG, y = 0 is at the top.
  const innerWidth = width - SPACE.left - SPACE.right;
  const bottom = height - SPACE.bottom;
  const findX = (index) => SPACE.left + (last === 0 ? innerWidth / 2 : (index / last) * innerWidth);
  const findY = (revenue) => bottom - (revenue / ticks.at(-1)) * (bottom - SPACE.top);

  const line = groups.map((group, index) => `${findX(index)},${findY(group.revenue)}`).join(" ");
  const group = groups[selected]; // undefined if nothing is selected

  function selectNearest(event) {
    const x = event.clientX - box.current.getBoundingClientRect().left - SPACE.left;
    const index = Math.round((x / innerWidth) * last);
    setSelected(Math.min(Math.max(index, 0), last));
  }

  function selectWithKeys(event) {
    if (event.key === "ArrowLeft") setSelected(Math.max((selected ?? last + 1) - 1, 0));
    if (event.key === "ArrowRight") setSelected(Math.min((selected ?? -1) + 1, last));
    if (event.key === "Escape") setSelected(null);
  }

  return (
    <div className="revenue-chart" ref={box} tabIndex={0} role="group"
      aria-label="Chart of the revenue. Use the left and right arrow keys to read it."
      onPointerMove={selectNearest} onPointerDown={selectNearest} onPointerLeave={() => setSelected(null)}
      onKeyDown={selectWithKeys} onBlur={() => setSelected(null)}>
      <svg width={width} height={height} aria-hidden="true">
        {ticks.map((tick) => (
          <g key={tick}>
            <line className="grid" x1={SPACE.left} x2={width - SPACE.right} y1={findY(tick)} y2={findY(tick)} />
            <text x={SPACE.left - 8} y={findY(tick) + 4} textAnchor="end">
              {formatShortPrice(tick)}
            </text>
          </g>
        ))}
        {findLabels(last, innerWidth).map((index) => (
          <text key={index} x={findX(index)} y={height - 6} textAnchor="middle">
            {formatDay(groups[index].from, false)}
          </text>
        ))}
        <polygon className="area" points={`${findX(0)},${bottom} ${line} ${findX(last)},${bottom}`} />
        <polyline className="line" points={line} />
        {last === 0 && <circle className="point" cx={findX(0)} cy={findY(groups[0].revenue)} r="5" />}
        {group && (
          <>
            <line className="cross" x1={findX(selected)} x2={findX(selected)} y1={SPACE.top} y2={bottom} />
            <circle className="point" cx={findX(selected)} cy={findY(group.revenue)} r="5" />
          </>
        )}
      </svg>
      {/* role="status": a screen reader reads the new text */}
      <div role="status">
        {group && (
          <p className="chart-tip" style={{ left: Math.min(Math.max(findX(selected), 90), width - 90) }}>
            {formatDays(group.from, group.to)}
            <strong>{formatPrice(group.revenue)}</strong>
            {formatNumber(group.orders)} {group.orders === 1 ? "order" : "orders"}
          </p>
        )}
      </div>
    </div>
  );
}

/** The points that get a date below. Each date needs about 70 pixels, so a phone shows fewer. */
function findLabels(last, innerWidth) {
  const count = Math.min(last, Math.max(Math.floor(innerWidth / 70), 1));
  if (count === 0) {
    return [0];
  }
  return Array.from({ length: count + 1 }, (_, number) => Math.round((number / count) * last));
}

/** The width of an element in pixels. It changes when the window changes. */
function useWidth(element) {
  const [width, setWidth] = useState(600);
  useEffect(() => {
    const observer = new ResizeObserver(([entry]) => setWidth(entry.contentRect.width));
    observer.observe(element.current);
    return () => observer.disconnect();
  }, [element]);
  return width;
}
