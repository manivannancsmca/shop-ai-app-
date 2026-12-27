import { useState } from "react";
import { Link } from "react-router";
import { formatNumber, formatPrice } from "../../shared/formatters.js";
import { useCustomer } from "./adminHooks.js";
import { addUsage } from "./aiUsage.js";
import { share } from "./dashboard/reportMath.js";
import { formatDay } from "./dashboard/texts.js";
import { ListTabs } from "./ListTabs.jsx";

const FEATURES = {
  PRODUCTS: "Questions about products",
  RULES: "Questions about our rules",
  ORDERS: "Questions about orders",
  REVIEWS: "Summaries of reviews",
};

const TABS = [["features", "Kind of question"], ["models", "Model"], ["customers", "Top customers"], ["days", "Day"]];

/** The same answers, counted in four ways. Only one table is open, so the page stays short. */
export function AiUsageTable({ report }) {
  const [tab, setTab] = useState("features");
  const title = TABS.find(([name]) => name === tab)[1];
  const { answers: allAnswers } = addUsage(report.days); // "customers" has only the first 10

  function findName(name) {
    if (tab === "features") return FEATURES[name] ?? name;
    if (tab === "days") return formatDay(name);
    return tab === "customers" ? "All guests" : name; // the customers have a link, see CustomerName
  }

  return (
    <section className="card ai-table-card">
      <div className="ai-card-head">
        <h2>Who and what</h2>
        <div className="segments">
          <ListTabs tabs={TABS} chosen={tab} onChoose={setTab} label="Count the answers by" />
        </div>
      </div>
      {/* tabIndex: the keyboard can scroll a long table */}
      <div className="table-box scroll-table" tabIndex={0} role="group" aria-label={`Usage: ${title}`}>
        <table>
          <thead>
            <tr>
              <th>{title}</th>
              <th>Share of answers</th>
              <th className="number">Answers</th>
              <th className="number">Tokens read</th>
              <th className="number">Tokens written</th>
              <th className="number">Cost</th>
            </tr>
          </thead>
          <tbody>
            {report[tab].map(({ name, answers, inputTokens, outputTokens, cost }) => {
              const percent = share(answers, allAnswers);
              return (
                <tr key={name}>
                  <td className={tab === "customers" ? "ai-customer" : "ai-name"}>
                    {tab === "customers" && name !== "guest" ? <CustomerName id={name} /> : findName(name)}
                  </td>
                  <td>
                    <div className="ai-share">
                      <span className="bar-line">
                        <span style={{ width: `${percent}%` }} />
                      </span>
                      {percent}%
                    </div>
                  </td>
                  <td className="number">{formatNumber(answers)}</td>
                  <td className="number">{formatNumber(inputTokens)}</td>
                  <td className="number">{formatNumber(outputTokens)}</td>
                  <td className="number">{formatPrice(cost)}</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
    </section>
  );
}

/** The report has only the id. The name is in identity-service. Without an answer from there, the id is still useful. */
function CustomerName({ id }) {
  const { data: customer, error } = useCustomer(id);
  if (error?.status === 404) return "Deleted customer";
  return <Link to={`/admin/customers/${id}`}>{customer?.fullName ?? id}</Link>;
}
