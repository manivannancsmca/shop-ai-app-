import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatNumber, formatPrice } from "../../shared/formatters.js";
import { AiSettings } from "./AiSettings.jsx";
import { useAdminList } from "./adminHooks.js";

const FEATURES = {
  PRODUCTS: "Questions about products",
  RULES: "Questions about our rules",
  ORDERS: "Questions about orders",
  REVIEWS: "Summaries of reviews",
};

/** What the assistant costs, and the switches to stop it. */
export function AdminAiPage() {
  const [params, setParams] = useSearchParams({ days: "7" });
  const { data, error } = useAdminList("/api/admin/ai/usage", params);

  return (
    <>
      <title>AI assistant | Kadai admin</title>
      <h1>AI assistant</h1>
      <ErrorMessage error={error} />
      {data && <Today report={data} />}
      <AiSettings />
      <section>
        <h2>Usage</h2>
        <p className="quiet">
          We count only answers that needed the AI model. We do not save the questions of the customers here.
        </p>
        <div className="admin-filters">
          <Field as="select" label="Show" value={params.get("days")} onChange={(event) => setParams({ days: event.target.value })}>
            <option value="1">Today</option>
            <option value="7">Last 7 days</option>
            <option value="30">Last 30 days</option>
          </Field>
        </div>
        {data?.days.length === 0 && <p>Nobody used the assistant in this time.</p>}
        {data?.days.length > 0 && (
          <>
            <UsageTable title="Day" sums={data.days} />
            <UsageTable title="Kind of question" sums={data.features} names={FEATURES} />
            <UsageTable title="Model" sums={data.models} />
            <UsageTable title="Customers who use the most" sums={data.customers} />
          </>
        )}
      </section>
    </>
  );
}

function Today({ report }) {
  const { spentToday, moneyPerDay, usedPercent } = report;
  return (
    <section>
      <p>
        <label>
          Today: {formatPrice(spentToday)} of {formatPrice(moneyPerDay)} ({usedPercent}%){" "}
          <progress max="100" value={usedPercent} />
        </label>
      </p>
      {usedPercent >= 100 && (
        <p className="error-message" role="alert">
          The money for today is used, so the assistant is off until midnight. The shop still works.
        </p>
      )}
      {usedPercent >= 50 && usedPercent < 100 && (
        <p className="notice" role="status">
          More than {usedPercent >= 80 ? 80 : 50}% of the money for today is used. At 100% the assistant stops until midnight.
        </p>
      )}
    </section>
  );
}

function UsageTable({ title, sums, names = {} }) {
  return (
    <div className="table-box usage-table">
      <table>
        <thead>
          <tr>
            <th>{title}</th>
            <th className="number">Answers</th>
            <th className="number">Tokens read</th>
            <th className="number">Tokens written</th>
            <th className="number">Cost</th>
          </tr>
        </thead>
        <tbody>
          {sums.map(({ name, answers, inputTokens, outputTokens, cost }) => (
            <tr key={name}>
              <td>{names[name] ?? name}</td>
              <td className="number">{formatNumber(answers)}</td>
              <td className="number">{formatNumber(inputTokens)}</td>
              <td className="number">{formatNumber(outputTokens)}</td>
              <td className="number">{formatPrice(cost)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
