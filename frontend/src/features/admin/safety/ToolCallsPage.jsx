import { Link } from "react-router";
import { formatDateTime, formatNumber } from "../../../shared/formatters.js";
import { useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { ListBox } from "../ListBox.jsx";
import { useListAddress } from "../listHooks.js";
import { SafetyPage } from "./SafetyPage.jsx";
import { RESULTS, TOOL_TITLES } from "./toolCallTexts.js";

const TABS = [["", "All"], ...Object.entries(RESULTS).map(([result, { text }]) => [result, text])];

/** Every time the AI used our shop: for whom, what it did, and if it worked. */
export function ToolCallsPage() {
  const address = useListAddress();
  const filter = new URLSearchParams({ q: address.text, page: address.page, size: address.size });
  const result = address.params.get("result");
  if (result) filter.set("result", result);
  const customerId = address.params.get("customerId");
  if (customerId) filter.set("customerId", customerId);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/ai/tool-calls", filter);

  return (
    <SafetyPage title="What the AI did" above={
      <p className="quiet ai-note">
        The AI can only read, and prepare an order that the customer must confirm. We do not save what it searched for,
        because this can be private.
      </p>
    }>
      {customerId && (
        <p className="only-customer">
          Only customer {customerId}. <Link to="/admin/ai-safety/tools">Show all customers</Link>
        </p>
      )}
      <ListBox name="Actions" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={TABS}
        placeholder="Customer ID or trace ID" tabName="result" list={data} emptyText="The AI did nothing here.">
        <div className="table-box row-list tool-list" key={address.params.toString()} tabIndex={0} role="group"
          aria-label="Actions" aria-busy={isPlaceholderData}>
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
              {data?.calls.map((call) => (
                <tr key={call.id}>
                  <td>{formatDateTime(call.occurredAt)}</td>
                  <td>{TOOL_TITLES[call.tool] ?? call.tool}</td>
                  <td>
                    <Link to={`/admin/ai-safety/tools?customerId=${encodeURIComponent(call.customerId)}`}>
                      {call.customerId}
                    </Link>
                  </td>
                  <td>
                    <Badge tone={RESULTS[call.result]?.tone}>{RESULTS[call.result]?.text ?? call.result}</Badge>
                    <p className="quiet">{formatNumber(call.durationMs)} ms</p>
                  </td>
                  <td className="trace">{call.traceId || "-"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ListBox>
    </SafetyPage>
  );
}
