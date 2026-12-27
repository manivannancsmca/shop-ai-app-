import { useEffect, useState } from "react";
import { Link, useLocation, useNavigationType, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { HelpContact } from "./HelpContact.jsx";
import { useHelpDocuments, useHelpTexts } from "./helpHooks.js";
import { findSections, helpIcon, sectionId } from "./helpTexts.js";

const MAX_TOPICS = 8; // for each card, so a long help page does not make this page long

/** A card for each help page with its topics. The search looks in all the texts. */
export function HelpPage() {
  const [params, setParams] = useSearchParams();
  const location = useLocation();
  const navigationType = useNavigationType();
  const [search, setSearch] = useState(params.get("q") ?? "");
  const { data: documents, error } = useHelpDocuments();
  const { texts, isLoading, error: textError } = useHelpTexts(documents ?? []);
  const isSearching = search.trim() !== "";

  // The search is also in the address, so it is still there when the customer opens an answer and comes back.
  // "replace": a letter is not a new step in the history
  function changeSearch(text) {
    setSearch(text);
    setParams(text ? { q: text } : {}, { replace: true, preventScrollReset: true });
  }

  // A click on "Help" at the top of the page, or "back" in the browser: the address has the right search.
  // Not for "REPLACE", that is typing: the address can be one letter behind the field
  useEffect(() => {
    if (navigationType !== "REPLACE") {
      setSearch(new URLSearchParams(location.search).get("q") ?? "");
    }
  }, [location, navigationType]);

  return (
    <>
      <title>Help | Kadai</title>
      <div className="cart-head">
        <div>
          <h1>Help</h1>
          <p className="quiet">Choose a topic, or search in all the answers.</p>
        </div>
        {documents?.length > 0 && (
          <div className="search-box help-search">
            <Icon name="search" />
            <input type="search" aria-label="Search in the help pages" placeholder="Search, for example: refund"
              maxLength={100} autoComplete="off" value={search} onChange={(event) => changeSearch(event.target.value)} />
          </div>
        )}
      </div>
      <ErrorMessage error={error ?? textError} />
      {!documents && !error && <Loading shape="text" />}
      {documents?.length === 0 && <EmptyState icon="document" text="There are no help pages yet." />}
      {isSearching ? (
        isLoading ? <Loading shape="text" /> : <SearchResults sections={findSections(texts, search)} isComplete={!textError} />
      ) : (
        <ul className="help-list">
          {documents?.map(({ id, title }) => (
            <li key={id} className="card">
              <HelpCard id={id} title={title} sections={texts.find((text) => text.id === id)?.sections ?? []} />
            </li>
          ))}
        </ul>
      )}
      <HelpContact />
    </>
  );
}

function HelpCard({ id, title, sections }) {
  // The index is from before the filter, because it is in the address
  const topics = sections.map((section, index) => ({ title: section.title, index })).filter((topic) => topic.title);
  const more = topics.length - MAX_TOPICS;
  return (
    <>
      <h2>
        <Link to={`/help/${id}`}>
          <Icon name={helpIcon(title)} /> <span>{title}</span>
        </Link>
      </h2>
      <ul>
        {topics.slice(0, MAX_TOPICS).map((topic) => (
          <li key={topic.index}>
            <Link to={`/help/${id}#${sectionId(topic.index)}`}>{topic.title}</Link>
          </li>
        ))}
      </ul>
      {more > 0 && (
        <Link className="more-link" to={`/help/${id}`}>
          {more} more <Icon name="arrow" />
        </Link>
      )}
    </>
  );
}

/** isComplete is false if a help page did not load. Then the answer could be in that page. */
function SearchResults({ sections, isComplete }) {
  return (
    <>
      <p role="status" className="help-count">
        {sections.length === 0 && isComplete && "We found no answer. Try another word, or ask us below."}
        {sections.length === 1 && "1 answer"}
        {sections.length > 1 && `${sections.length} answers`}
        {sections.length > 0 && !isComplete && ". "}
        {!isComplete && "We could not search in all help pages. Please try again later, or ask us below."}
      </p>
      <ul className="help-results">
        {sections.map(({ documentId, documentTitle, index, title, text }) => (
          <li key={`${documentId}-${index}`} className="card">
            <h2>
              <Link to={`/help/${documentId}#${sectionId(index)}`}>{title}</Link>
            </h2>
            <p>{text}</p>
            <p className="quiet">{documentTitle}</p>
          </li>
        ))}
      </ul>
    </>
  );
}
