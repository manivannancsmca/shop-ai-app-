import { formatNumber } from "../../../shared/formatters.js";
import { share } from "../dashboard/reportMath.js";
import { CountBar } from "./CountBar.jsx";

/**
 * How many answers were good in the last 30 days.
 * @param {{good: number, bad: number, goodTitle: string, badTitle: string, emptyText: string}} props
 */
export function AnswerQuality({ good, bad, goodTitle, badTitle, emptyText }) {
  const total = good + bad;
  return (
    <section className="card">
      <h2>Last 30 days</h2>
      {total === 0 && <p className="quiet">{emptyText}</p>}
      {total > 0 && (
        <>
          <p className="big-number">
            <strong>{share(good, total)}%</strong> {goodTitle.toLowerCase()}
          </p>
          <ul>
            <li>
              <CountBar title={goodTitle} text={formatNumber(good)} percent={share(good, total)} />
            </li>
            <li>
              <CountBar title={badTitle} text={formatNumber(bad)} percent={share(bad, total)} />
            </li>
          </ul>
        </>
      )}
    </section>
  );
}
