import { growth } from "./reportMath.js";

/** "▲ 12.5%". The arrow says the same as the colour, for people who cannot see the colour. */
export function Growth({ now, before }) {
  const percent = growth(now, before);
  if (percent === null) {
    return <span className="quiet">No numbers before</span>;
  }
  if (percent === 0) {
    return <span className="quiet">No change</span>;
  }
  const isMore = percent > 0;
  return (
    <span className={isMore ? "growth-more" : "growth-less"}>
      <span aria-hidden="true">{isMore ? "▲" : "▼"}</span>
      <span className="visually-hidden">{isMore ? "more" : "less"}</span> {Math.abs(percent)}%
    </span>
  );
}
