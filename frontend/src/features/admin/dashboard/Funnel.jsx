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

/** How many visitors reach each step on the way to a sale. */
export function Funnel({ report }) {
  return (
    <section className="card wide">
      <SectionTitle title="From visit to sale" />
      <FunnelSteps report={report} />
    </section>
  );
}

export function FunnelSteps({ report }) {
  const { visits, purchases } = report.totals;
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
      {/* We count visits only since this page exists, so old days can have more orders than visits */}
      {visits > 0 && visits >= purchases && (
        <p className="funnel-result">
          <strong>{share(purchases, visits)}%</strong> of the visits end with a paid order.
        </p>
      )}
    </>
  );
}
