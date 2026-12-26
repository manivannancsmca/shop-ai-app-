import { formatNumber } from "../../../shared/formatters.js";
import { SectionTitle } from "../../../shop/SectionTitle.jsx";
import { listSources } from "./reportMath.js";

/** Where the visitors come from. features/visits/visits.js finds it out. */
export function SourceBars({ sources }) {
  return (
    <section className="card">
      <SectionTitle title="Traffic sources" />
      <SourceList sources={sources} />
    </section>
  );
}

export function SourceList({ sources }) {
  const list = listSources(sources);
  if (list[0].count === 0) {
    return <p className="quiet">We counted no visitors in this time.</p>;
  }
  return (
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
  );
}
