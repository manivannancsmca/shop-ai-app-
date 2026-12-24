import { formatNumber } from "../../../shared/formatters.js";
import { SectionTitle } from "../../../shop/SectionTitle.jsx";
import { listSources } from "./reportMath.js";

/** Where the visitors come from. features/visits/visits.js finds it out. */
export function SourceBars({ sources }) {
  const list = listSources(sources);
  return (
    <section className="card">
      <SectionTitle title="Traffic sources" />
      {list[0].count === 0 ? (
        <p className="quiet">We counted no visitors in this time.</p>
      ) : (
        <ul className="bars">
          {list.map(({ title, count, percent }) => (
            <li key={title}>
              <span>{title}</span>
              <span className="bar-line">
                <span style={{ width: `${percent}%` }} />
              </span>
              <strong>{percent}%</strong>
              <span className="quiet number">{formatNumber(count)}</span>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
