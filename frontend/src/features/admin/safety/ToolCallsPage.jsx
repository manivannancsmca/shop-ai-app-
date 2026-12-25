import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { Field } from "../../../shared/Field.jsx";
import { formatDateTime, formatNumber } from "../../../shared/formatters.js";
import { useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { PageButtons } from "../PageButtons.jsx";
import { SafetyMenu } from "./SafetyMenu.jsx";
import { RESULTS, TOOL_TITLES } from "./toolCallTexts.js";

/** Every time the AI used our shop: for whom, what it did, and if it worked. */
export function ToolCallsPage() {
  const [params, setParams] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/ai/tool-calls", params);
  const customerId = params.get("customerId");

  function chooseResult(event) {
    const next = new URLSearchParams(params);
    next.delete("page");
    if (event.target.value) next.set("result", event.target.value);
    else next.delete("result");
    setParams(next);
  }

  return (
    <>
      <title>What the AI did | Kadai admin</title>
      <SafetyMenu />
      <p className="quiet">
        The AI can only read, and prepare an order that the customer must confirm. We do not save what it searched for,
        because this can be private.
      </p>
      <div className="admin-filters">
        <Field as="select" label="Result" value={params.get("result") ?? ""} onChange={chooseResult} required={false}>
          <option value="">All</option>
          {Object.entries(RESULTS).map(([result, { text }]) => (
            <option key={result} value={result}>
              {text}
            </option>
          ))}
        </Field>
      </div>
      {customerId && (
        <p>
          Only customer {customerId}. <Link to="/admin/ai-safety/tools">Show all customers</Link>
        </p>
      )}
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>The AI did nothing here.</p>}
      {data?.calls.length > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Time</th>
                <th>What the AI did</th>
                <th>Customer</th>
                <th>Result</th>
                <th>Trace ID</th>
              </tr>
            </thead>
            <tbody>
              {data.calls.map((call) => (
                <tr key={call.id}>
                  <td>{formatDateTime(call.occurredAt)}</td>
                  <td className="long-text">{TOOL_TITLES[call.tool] ?? call.tool}</td>
                  <td>
                    <Link to={`/admin/ai-safety/tools?customerId=${encodeURIComponent(call.customerId)}`}>
                      {call.customerId}
                    </Link>
                  </td>
                  <td>
                    <Badge tone={RESULTS[call.result]?.tone}>{RESULTS[call.result]?.text ?? call.result}</Badge>
                    <p className="quiet">{formatNumber(call.durationMs)} ms</p>
                  </td>
                  <td className="long-text">{call.traceId || "-"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <PageButtons list={data} />}
    </>
  );
}
