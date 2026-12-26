import { useState } from "react";
import { Link } from "react-router";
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
  const [search, setSearch] = useState("");
  const { data: documents, error } = useHelpDocuments();
  const { texts, isLoading, error: textError } = useHelpTexts(documents ?? []);
  const isSearching = search.trim() !== "";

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
              maxLength={100} autoComplete="off" value={search} onChange={(event) => setSearch(event.target.value)} />
          </div>
        )}
      </div>
      <ErrorMessage error={error ?? textError} />
      {!documents && !error && <Loading />}
      {documents?.length === 0 && <EmptyState icon="document" text="There are no help pages yet." />}
      {isSearching ? (
        isLoading ? <Loading /> : <SearchResults sections={findSections(texts, search)} />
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

function SearchResults({ sections }) {
  return (
    <>
      <p role="status" className="help-count">
        {sections.length === 0 && "We found no answer. Try another word, or ask us below."}
        {sections.length === 1 && "1 answer"}
        {sections.length > 1 && `${sections.length} answers`}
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
