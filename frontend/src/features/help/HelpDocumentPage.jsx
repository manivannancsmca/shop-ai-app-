import { useEffect, useRef } from "react";
import { Link, useLocation, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { HelpContact } from "./HelpContact.jsx";
import { useHelpDocument, useHelpDocuments } from "./helpHooks.js";
import { helpIcon, sectionId } from "./helpTexts.js";

/** The other help pages on the left, and the answers of this page next to each other. */
export function HelpDocumentPage() {
  const { id } = useParams();
  const { hash } = useLocation();
  const { data: document, error } = useHelpDocument(id);

  if (!document) {
    return error ? <ErrorMessage error={error} /> : <Loading shape="text" />;
  }
  return (
    <>
      <title>{`${document.title} | Kadai`}</title>
      <Breadcrumb links={[{ to: "/", text: "Home" }, { to: "/help", text: "Help" }]} current={document.title} />
      <h1>{document.title}</h1>
      <div className="help-layout">
        <HelpPages currentId={document.id} />
        <div className="help-sections">
          {document.sections.map((section, index) => (
            <HelpSection key={`${document.id}-${index}`} id={sectionId(index)} section={section}
              isChosen={hash === `#${sectionId(index)}`} />
          ))}
        </div>
      </div>
      <HelpContact />
    </>
  );
}

function HelpPages({ currentId }) {
  const { data: documents } = useHelpDocuments(); // without this list, the page is still good to read
  return (
    <nav className="card help-pages" aria-label="Help pages">
      <ul className="account-links">
        {documents?.map(({ id, title }) => (
          <li key={id}>
            <Link to={`/help/${id}`} aria-current={id === currentId ? "page" : undefined}>
              <Icon name={helpIcon(title)} /> <span>{title}</span>
            </Link>
          </li>
        ))}
      </ul>
    </nav>
  );
}

/** isChosen: the customer clicked on this topic. The text before the first heading has no title. */
function HelpSection({ id, section, isChosen }) {
  const place = useRef(null);

  // The browser cannot do this, because the text comes after the page
  useEffect(() => {
    if (isChosen) {
      place.current.scrollIntoView({ block: "center" });
    }
  }, [isChosen]);

  if (!section.title) {
    return (
      <p ref={place} id={id} className="help-text help-intro">
        {section.text}
      </p>
    );
  }
  return (
    <section ref={place} id={id} className={isChosen ? "card chosen" : "card"}>
      <h2>{section.title}</h2>
      <p className="help-text">{section.text}</p>
    </section>
  );
}
