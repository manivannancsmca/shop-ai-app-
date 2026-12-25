import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { Field } from "../../../shared/Field.jsx";
import { formatDateTime, formatNumber } from "../../../shared/formatters.js";
import { useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { PageButtons } from "../PageButtons.jsx";
import { SafetyMenu } from "./SafetyMenu.jsx";
import { GUARDRAIL_TITLES } from "./safetyTexts.js";

/** What our checks stopped, before or after the AI model. The customer never saw these answers. */
export function BlocksPage() {
  const [params, setParams] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/ai/blocks", params);
  const { data: report } = useAdminList("/api/admin/ai/safety", "days=30");

  function chooseGuardrail(event) {
    setParams(event.target.value ? { guardrail: event.target.value } : {});
  }

  return (
    <>
      <title>Blocked by our checks | Kadai admin</title>
      <SafetyMenu />
      <p className="quiet">
        The customer never saw these answers, and got a safe text instead. The quality tests are in this list too.
      </p>
      {report?.blocks.length > 0 && <Counts blocks={report.blocks} />}
      <div className="admin-filters">
        <Field as="select" label="Check" value={params.get("guardrail") ?? ""} onChange={chooseGuardrail} required={false}>
          <option value="">All</option>
          {Object.entries(GUARDRAIL_TITLES).map(([guardrail, title]) => (
            <option key={guardrail} value={guardrail}>
              {title}
            </option>
          ))}
        </Field>
      </div>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>Nothing was blocked.</p>}
      {data?.blocks.length > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Check</th>
                <th>Question</th>
                <th>What the AI wrote</th>
              </tr>
            </thead>
            <tbody>
              {data.blocks.map((block) => (
                <tr key={block.id}>
                  <td>
                    <Badge tone={block.guardrail === "ATTACK" ? "error" : undefined}>
                      {GUARDRAIL_TITLES[block.guardrail] ?? block.guardrail}
                    </Badge>
                    <p className="quiet">{formatDateTime(block.occurredAt)}</p>
                  </td>
                  <td className="long-text">{block.question || "-"}</td>
                  <td className="long-text">{block.blockedAnswer || "-"}</td>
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

function Counts({ blocks }) {
  return (
    <section>
      <h2>Last 30 days</h2>
      <ul className="tiles">
        {blocks.map(({ guardrail, count }) => (
          <li key={guardrail} className="tile tile-open">
            <strong>{formatNumber(count)}</strong>
            <span>{GUARDRAIL_TITLES[guardrail] ?? guardrail}</span>
          </li>
        ))}
      </ul>
    </section>
  );
}
