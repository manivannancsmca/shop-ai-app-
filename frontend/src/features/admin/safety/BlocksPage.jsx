import { formatDateTime, formatNumber } from "../../../shared/formatters.js";
import { useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { ListBox } from "../ListBox.jsx";
import { share } from "../dashboard/reportMath.js";
import { useListAddress } from "../listHooks.js";
import { CountBar } from "./CountBar.jsx";
import { SafetyPage } from "./SafetyPage.jsx";
import { GUARDRAIL_TITLES } from "./safetyTexts.js";

/** What our checks stopped, before or after the AI model. The customer never saw these answers. */
export function BlocksPage() {
  const address = useListAddress();
  const filter = new URLSearchParams({ q: address.text, page: address.page, size: address.size, ...address.options });
  const guardrail = address.params.get("guardrail");
  if (guardrail) filter.set("guardrail", guardrail);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/ai/blocks", filter);
  const { data: report } = useAdminList("/api/admin/ai/safety", "days=30");

  return (
    <SafetyPage title="Blocked by our checks" side={
      <>
        {report && (
          <Checks blocks={report.blocks} chosen={guardrail ?? ""} onChoose={(name) => address.change({ guardrail: name })} />
        )}
        <p className="quiet ai-note">
          The customer never saw these answers, and got a safe text instead. The quality tests are in this list too.
        </p>
      </>
    }>
      <ListBox name="Answers" total={data?.total} isOld={isPlaceholderData} error={error} address={address}
        days="Day"
        placeholder="Question or answer" tabName="guardrail" list={data} emptyText="Nothing was blocked.">
        <ul className="item-list" tabIndex={0} aria-label="Answers" aria-busy={isPlaceholderData}>
          {data?.blocks.map((block) => (
            <Block key={block.id} block={block} />
          ))}
        </ul>
      </ListBox>
    </SafetyPage>
  );
}

function Block({ block }) {
  return (
    <li>
      <div className="item-head">
        <strong className="review-text">{block.question || "No question"}</strong>
        <Badge tone={block.guardrail === "ATTACK" ? "error" : undefined}>
          {GUARDRAIL_TITLES[block.guardrail] ?? block.guardrail}
        </Badge>
        <span className="quiet">{formatDateTime(block.occurredAt)}</span>
      </div>
      {block.blockedAnswer && <p className="problem">The AI wrote: {block.blockedAnswer}</p>}
    </li>
  );
}

/** How often each check stopped an answer. A click shows only these answers in the list. */
function Checks({ blocks, chosen, onChoose }) {
  const counts = new Map(blocks.map(({ guardrail, count }) => [guardrail, count]));
  const names = new Set([...Object.keys(GUARDRAIL_TITLES), ...counts.keys()]);
  const total = blocks.reduce((sum, { count }) => sum + count, 0);
  const lines = [...names]
    .map((name) => ({ name, title: GUARDRAIL_TITLES[name] ?? name, count: counts.get(name) ?? 0 }))
    .sort((a, b) => b.count - a.count);

  return (
    <section className="card">
      <h2>Last 30 days</h2>
      <div className="check-buttons" role="group" aria-label="Show only one check">
        {[{ name: "", title: "All", count: total }, ...lines].map(({ name, title, count }) => (
          <button key={name} aria-pressed={name === chosen} onClick={() => onChoose(name)}>
            <CountBar title={title} text={formatNumber(count)} percent={share(count, total)} />
          </button>
        ))}
      </div>
    </section>
  );
}
