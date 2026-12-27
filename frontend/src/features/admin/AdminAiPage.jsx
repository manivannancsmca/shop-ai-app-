import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatNumber, formatPrice } from "../../shared/formatters.js";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useAdminList, useAiSettings } from "./adminHooks.js";
import { AiSettings } from "./AiSettings.jsx";
import { addUsage, fillDays } from "./aiUsage.js";
import { AiUsageChart } from "./AiUsageChart.jsx";
import { AiUsageTable } from "./AiUsageTable.jsx";
import { Badge } from "./Badge.jsx";
import { today } from "./dashboard/period.js";
import { ListTabs } from "./ListTabs.jsx";

const DAYS = [["1", "Today"], ["7", "Last 7 days"], ["30", "Last 30 days"]];

/** What the assistant costs, and the switches to stop it. On a computer, everything is on one screen. */
export function AdminAiPage() {
  const [params, setParams] = useSearchParams({ days: "7" });
  const days = params.get("days");
  const { data: report, error, isPlaceholderData } = useAdminList("/api/admin/ai/usage", params);

  return (
    <>
      <title>AI assistant | Kadai admin</title>
      <div className="ai-head">
        <h1>AI assistant</h1>
        <AssistantStatus usedPercent={report?.usedPercent} />
        <div className="segments">
          <ListTabs tabs={DAYS} chosen={days} onChoose={(chosen) => setParams({ days: chosen })} label="Time" />
        </div>
      </div>
      <ErrorMessage error={error} />
      {report && <MoneyWarning usedPercent={report.usedPercent} />}
      <div className="ai-layout">
        <div className="ai-usage" aria-busy={isPlaceholderData}>
          {!report && !error && <Loading shape="report" />}
          {report && <Stats report={report} />}
          {report?.days.length === 0 && (
            <EmptyState icon="chat" text="Nobody used the assistant in this time" />
          )}
          {report?.days.length > 0 && (
            <>
              {Number(days) > 1 && <AiUsageChart days={fillDays(report.days, Number(days), today())} />}
              <AiUsageTable report={report} />
            </>
          )}
          <p className="quiet ai-note">
            We count only answers that needed the AI model. We do not save the questions of the customers here.
          </p>
        </div>
        <AiSettings />
      </div>
    </>
  );
}

function AssistantStatus({ usedPercent }) {
  const { data: settings } = useAiSettings();
  if (!settings || usedPercent === undefined) {
    return null;
  }
  if (!settings.assistantOn) {
    return <Badge tone="error">Switched off</Badge>;
  }
  return usedPercent >= 100 ? <Badge tone="error">Off until midnight</Badge> : <Badge tone="success">On</Badge>;
}

function MoneyWarning({ usedPercent }) {
  if (usedPercent >= 100) {
    return (
      <p className="error-message" role="alert">
        The money for today is used, so the assistant is off until midnight. The shop still works.
      </p>
    );
  }
  if (usedPercent >= 50) {
    return (
      <p className="notice ai-warning" role="status">
        More than {usedPercent >= 80 ? 80 : 50}% of the money for today is used. At 100% the assistant stops until midnight.
      </p>
    );
  }
  return null;
}

function Stats({ report }) {
  const { spentToday, moneyPerDay, usedPercent, days } = report;
  const total = addUsage(days);
  return (
    <ul className="ai-stats">
      <Stat icon="rupee" title="Used today" text={formatPrice(spentToday)}>
        <progress max="100" value={usedPercent} aria-label="Money used today" />
        {usedPercent}% of {formatPrice(moneyPerDay)}
      </Stat>
      <Stat icon="chat" title="Answers" text={formatNumber(total.answers)}>
        In the chosen time
      </Stat>
      <Stat icon="document" title="Tokens" text={formatNumber(total.inputTokens + total.outputTokens)}>
        {formatNumber(total.inputTokens)} read, {formatNumber(total.outputTokens)} written
      </Stat>
      <Stat icon="card" title="Cost" text={formatPrice(total.cost)}>
        In the chosen time
      </Stat>
    </ul>
  );
}

function Stat({ icon, title, text, children }) {
  return (
    <li className="card">
      <h2>
        <Icon name={icon} />
        {title}
      </h2>
      <strong>{text}</strong>
      <p className="quiet">{children}</p>
    </li>
  );
}
