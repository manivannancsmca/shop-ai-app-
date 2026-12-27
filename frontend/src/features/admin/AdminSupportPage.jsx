import { useState } from "react";
import { Link } from "react-router";
import { formatDateTime } from "../../shared/formatters.js";
import { SUPPORT_TITLES, SUPPORT_TONES } from "../support/supportTexts.js";
import { useQuestions } from "./adminHooks.js";
import { AnswerQuestion } from "./AnswerQuestion.jsx";
import { Badge } from "./Badge.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { TableHead } from "./TableHead.jsx";
import { SidePanel } from "./SidePanel.jsx";
import { useWaitingTabs } from "./waitingTabs.js";

const TABS = [["", "All"], ...Object.entries(SUPPORT_TITLES)];

const COLUMNS = [
  { title: "Number", sort: "id", kind: "number" },
  { title: "Question" },
  { title: "Asked", sort: "createdAt", kind: "date" },
  { title: "Status", sort: "status", kind: "group" },
];

/**
 * Questions of customers that "Ask Kadai" could not answer.
 * On a big screen the page is as high as the window, and only the rows of the table scroll.
 */
export function AdminSupportPage() {
  const address = useListAddress();
  const { data, error, isPlaceholderData } = useQuestions(address);
  const [chosen, setChosen] = useState(null);
  const [sent, setSent] = useState("");
  const tabs = useWaitingTabs(TABS, (tab) => `/admin/support?status=${tab}`);

  function choose(question) {
    setSent("");
    setChosen(question);
  }

  return (
    <div className="list-page">
      <title>Questions | Kadai admin</title>
      <div className="ai-head">
        <div>
          <h1>Questions</h1>
          {!sent && (
            <p className="quiet ai-note">
              The same question comes often? Write it into a <Link to="/admin/documents">help document</Link>, and Ask
              Kadai can answer it.
            </p>
          )}
          <p className="ai-note saved-note" role="status">{sent}</p>
        </div>
      </div>
      <ListBox name="Questions" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={tabs}
        days="Asked" columns={COLUMNS}
        list={data} placeholder="Question number or words" emptyText="There are no questions here.">
        <QuestionRows address={address} questions={data?.requests} isOld={isPlaceholderData}
          onChoose={choose} />
      </ListBox>
      {chosen && (
        <SidePanel label={`Question ${chosen.number}`} onClosed={() => setChosen(null)}>
          {(close) => (
            // Another admin can answer while the panel is open, so we take the newest one from the list
            <AnswerQuestion question={data?.requests.find((question) => question.id === chosen.id) ?? chosen} close={close}
              onSent={() => setSent(`Answer sent: ${chosen.number}.`)} />
          )}
        </SidePanel>
      )}
    </div>
  );
}

function QuestionRows({ address, questions, isOld, onChoose }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list question-list" tabIndex={0} role="group" aria-label="Questions" aria-busy={isOld}>
      <table>
        <TableHead columns={COLUMNS} address={address} />
        <tbody>
          {questions.map((question) => (
            // The button covers the row, so only a title on the row can show a text that is cut
            <tr key={question.id} title={question.text}>
              <td>
                <button className="link-button" onClick={() => onChoose(question)}>
                  {question.number}
                </button>
              </td>
              <td>
                {question.firstId && <span className="quiet">More to S-{question.firstId}: </span>}
                {question.text}
              </td>
              <td>{formatDateTime(question.createdAt)}</td>
              <td>
                <Badge tone={SUPPORT_TONES[question.status]}>{SUPPORT_TITLES[question.status]}</Badge>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
