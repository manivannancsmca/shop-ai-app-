import { formatDateTime, formatNumber } from "../../../shared/formatters.js";
import { useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { ListBox } from "../ListBox.jsx";
import { useListAddress } from "../listHooks.js";
import { SafetyMenu } from "./SafetyMenu.jsx";
import { GUARDRAIL_TITLES } from "./safetyTexts.js";

const TABS = [["", "All"], ...Object.entries(GUARDRAIL_TITLES)];

/** What our checks stopped, before or after the AI model. The customer never saw these answers. */
export function BlocksPage() {
  const address = useListAddress();
  const filter = new URLSearchParams({ q: address.text, page: address.page, size: address.size });
  const guardrail = address.params.get("guardrail");
  if (guardrail) filter.set("guardrail", guardrail);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/ai/blocks", filter);
  const { data: report } = useAdminList("/api/admin/ai/safety", "days=30");

  return (
    <>
      <title>Blocked by our checks | Kadai admin</title>
      <SafetyMenu />
      <p className="quiet">
        The customer never saw these answers, and got a safe text instead. The quality tests are in this list too.
      </p>
      {report?.blocks.length > 0 && <Counts blocks={report.blocks} />}
      <ListBox name="Answers" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={TABS}
        placeholder="Question or answer" tabName="guardrail" list={data} emptyText="Nothing was blocked.">
        <ul className="item-list" aria-busy={isPlaceholderData}>
          {data?.blocks.map((block) => (
            <Block key={block.id} block={block} />
          ))}
        </ul>
      </ListBox>
    </>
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
