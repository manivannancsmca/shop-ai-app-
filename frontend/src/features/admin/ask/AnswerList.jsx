import { Link } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { formatNumber } from "../../../shared/formatters.js";
import { Loading } from "../../../shop/Loading.jsx";
import { today } from "../dashboard/period.js";
import { countText, daysText } from "./askTexts.js";

const MAX_ROWS = 5;

/**
 * One sentence with the number, the first rows, and the way to the complete list.
 * @param {{answer: {data?: object, error?: Error}, rows: object[], names: [string, string], what?: string,
 *   word?: string, onForgetWord?: () => void, asked?: string, days?: object, link: string}} props
 *   answer: from useQuery. rows: see AnswerRow. what and word: for the sentence, see countText.
 *   asked: the first day in the question. days: { from, to } if the list has only these days, see chooseDays.
 */
export function AnswerList({ answer, rows, names, what, word, onForgetWord, asked, days, link, children }) {
  const { data, error } = answer;
  if (error) return <ErrorMessage error={error} />;
  if (!data) return <Loading />;

  const total = data.total ?? rows.length;
  const when = days?.from && daysText(days, today());
  return (
    <>
      <p className="chat-answer">{countText(total, names, [what, when].filter(Boolean).join(" "), word)}</p>
      {data.correctedText && <p>Nothing has exactly this name. This is what I found for "{data.correctedText}".</p>}
      {asked && !when && <p className="quiet">This list has all days, not only the days of your question.</p>}
      {children}
      {total > 0 && (
        <ul className="ask-rows found-list">
          {rows.slice(0, MAX_ROWS).map((row) => (
            <AnswerRow key={row.id} {...row} />
          ))}
        </ul>
      )}
      <p className="ask-links">
        {total === 0 && word && (
          <button type="button" className="link-button" onClick={onForgetWord}>
            Show the list without "{word}"
          </button>
        )}
        {total > MAX_ROWS ? (
          <Link to={link}>See all {formatNumber(total)} {names[1]}</Link>
        ) : (
          <Link to={link}>Open the page</Link>
        )}
      </p>
    </>
  );
}

/** @param {{title: string, to?: string, text?: string, end?: string, badge?: object, picture?: object}} props */
function AnswerRow({ title, to, text, end, badge, picture }) {
  return (
    <li>
      {picture}
      <div>
        {to ? <Link to={to}>{title}</Link> : <strong>{title}</strong>}
        {text && <p className="quiet">{text}</p>}
      </div>
      <div className="found-end">
        {end && <strong>{end}</strong>}
        {badge}
      </div>
    </li>
  );
}
