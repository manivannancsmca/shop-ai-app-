import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../../shared/formatters.js";
import { useAdminChange, useAdminList } from "../adminHooks.js";
import { Badge } from "../Badge.jsx";
import { ListBox } from "../ListBox.jsx";
import { useListAddress } from "../listHooks.js";
import { AnswerQuality } from "./AnswerQuality.jsx";
import { SafetyPage } from "./SafetyPage.jsx";

const TABS = [["", "To check"], ["true", "Good"], ["false", "Bad"]];

/** Some answers of "Ask Kadai", picked by chance. The admin says if they are good. */
export function PickedAnswersPage() {
  const address = useListAddress();
  const filter = new URLSearchParams({ q: address.text, page: address.page, size: address.size, ...address.options });
  const good = address.params.get("good");
  if (good) filter.set("good", good);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/ai/picked-answers", filter);

  return (
    <SafetyPage title="Random check" side={
      <>
        {data && (
          <AnswerQuality good={data.good} bad={data.bad} goodTitle="Good" badTitle="Bad"
            days="Day"
            emptyText="Nobody checked an answer yet." />
        )}
        <p className="quiet ai-note">
          Most customers do not tell us about a bad answer. So we pick 2 of 100 answers by chance, and you check them. We
          do not save who asked, and delete the texts after 30 days.
        </p>
      </>
    }>
      <ListBox name="Answers" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={TABS}
        placeholder="Question or answer" tabName="good" list={data} emptyText="There are no answers here.">
        <ul className="item-list" tabIndex={0} aria-label="Answers" aria-busy={isPlaceholderData}>
          {data?.answers.map((answer) => (
            <PickedAnswer key={answer.id} answer={answer} />
          ))}
        </ul>
      </ListBox>
    </SafetyPage>
  );
}

function PickedAnswer({ answer }) {
  const decide = useAdminChange("PUT", `/api/admin/ai/picked-answers/${answer.id}/decision`);
  return (
    <li className="item-row">
      <div className="item-head">
        <strong className="review-text">{answer.question}</strong>
        {answer.good !== null && (
          <Badge tone={answer.good ? "success" : "error"}>{answer.good ? "Good" : "Bad"}</Badge>
        )}
        <span className="quiet">{formatDateTime(answer.occurredAt)}</span>
      </div>
      <p className="review-text">{answer.answer}</p>
      <ErrorMessage error={decide.error} />
      <div className="row-actions">
        {answer.good !== true && (
          <button className="button button-white button-small" disabled={decide.isPending}
            onClick={() => decide.mutate({ good: true })}>
            Good answer
          </button>
        )}
        {answer.good !== false && (
          <button className="button button-white button-small" disabled={decide.isPending}
            onClick={() => decide.mutate({ good: false })}>
            Bad answer
          </button>
        )}
      </div>
    </li>
  );
}
