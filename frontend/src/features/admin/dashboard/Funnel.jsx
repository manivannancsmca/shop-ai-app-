import { formatNumber } from "../../../shared/formatters.js";
import { Icon } from "../../../shop/Icon.jsx";
import { SectionTitle } from "../../../shop/SectionTitle.jsx";
import { Growth } from "./Growth.jsx";
import { share } from "./reportMath.js";

const STEPS = [
  { name: "visits", title: "Visits", icon: "people" },
  { name: "productViews", title: "Looked at a product", icon: "eye" },
  { name: "cartVisits", title: "Added to cart", icon: "cart" },
  { name: "purchases", title: "Paid orders", icon: "box" },
];

/** How many visitors reach each step on the way to a sale. Each step is a bar, so the big losses are easy to see. */
export function Funnel({ report }) {
  const { totals, previous } = report;
  const highest = Math.max(...STEPS.map(({ name }) => totals[name]), 1);
  return (
    <section className="card">
      <SectionTitle title="From visit to sale" />
      <ol className="funnel-bars">
        {STEPS.map(({ name, title, icon }) => (
          <li key={name}>
            <Icon name={icon} />
            <span>{title}</span>
            <strong>{formatNumber(totals[name])}</strong>
            <Growth now={totals[name]} before={previous[name]} />
            <span className="bar-line">
              <span style={{ width: `${(totals[name] / highest) * 100}%` }} />
            </span>
          </li>
        ))}
      </ol>
      <FunnelResult totals={totals} />
    </section>
  );
}

/** The same steps without bars, for the small card of the dashboard. */
export function FunnelSteps({ report }) {
  return (
    <>
      <ol className="funnel">
        {STEPS.map(({ name, title, icon }) => (
          <li key={name}>
            <span className="funnel-icon">
              <Icon name={icon} />
            </span>
            <strong>{formatNumber(report.totals[name])}</strong>
            <span>{title}</span>
            <Growth now={report.totals[name]} before={report.previous[name]} />
          </li>
        ))}
      </ol>
      <FunnelResult totals={report.totals} />
    </>
  );
}

function FunnelResult({ totals: { visits, purchases } }) {
  // We count visits only since this page exists, so old days can have more orders than visits
  if (visits === 0 || visits < purchases) {
    return null;
  }
  return (
    <p className="funnel-result">
      <strong>{share(purchases, visits)}%</strong> of the visits end with a paid order.
    </p>
  );
}
