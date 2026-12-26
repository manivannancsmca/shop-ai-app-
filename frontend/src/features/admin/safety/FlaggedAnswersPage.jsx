import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatDateTime, formatNumber } from "../../../shared/formatters.js";
import { useAdminChange, useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { ListBox } from "../ListBox.jsx";
import { useListAddress } from "../listHooks.js";
import { SafetyMenu } from "./SafetyMenu.jsx";
import { REASON_TITLES } from "./safetyTexts.js";

const TABS = [["false", "To check"], ["true", "Already checked"]];

/** Answers of "Ask Kadai" that customers did not like. */
export function FlaggedAnswersPage() {
  const address = useListAddress();
  const filter = new URLSearchParams({ q: address.text, page: address.page, size: address.size });
  const checked = address.params.get("checked");
  if (checked) filter.set("checked", checked);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/ai/flagged-answers", filter);
  const { data: report } = useAdminList("/api/admin/ai/safety", "days=30");

  return (
    <>
      <title>Flagged answers | Kadai admin</title>
      <SafetyMenu />
      <p className="quiet">
        We do not save who asked. We hide emails, phone numbers and order numbers, and delete the texts after 30 days.
      </p>
      {report && (
        <section>
          <h2>Last 30 days</h2>
          <ul className="tiles">
            <li className="tile tile-open">
              <strong>{formatNumber(report.helpful)}</strong> helpful answers
            </li>
            <li className="tile tile-open">
              <strong>{formatNumber(report.notHelpful)}</strong> not helpful
            </li>
          </ul>
        </section>
      )}
      <ListBox name="Answers" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={TABS}
        placeholder="Question or answer" tabName="checked" list={data} emptyText="There are no answers here.">
        <ul className="item-list" aria-busy={isPlaceholderData}>
          {data?.answers.map((answer) => (
            <FlaggedAnswer key={answer.id} answer={answer} />
          ))}
        </ul>
      </ListBox>
    </>
  );
}

function FlaggedAnswer({ answer }) {
  const check = useAdminChange("POST", `/api/admin/ai/flagged-answers/${answer.id}/check`);
  return (
    <li>
      <div className="item-head">
        <strong className="review-text">{answer.question}</strong>
        <Badge tone={answer.reason === "UNSAFE" ? "error" : "warning"}>{REASON_TITLES[answer.reason]}</Badge>
        <span className="quiet">{formatDateTime(answer.occurredAt)}</span>
      </div>
      <p className="review-text">{answer.answer}</p>
      <ErrorMessage error={check.error} />
      {!answer.checked && (
        <button className="button button-white button-small" disabled={check.isPending} onClick={() => check.mutate()}>
          Mark as checked
        </button>
      )}
    </li>
  );
}
