import { useQuery } from "@tanstack/react-query";
import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { request } from "../../shared/httpClient.js";

export function HelpDocumentPage() {
  const { id } = useParams();
  const { data: document, error } = useQuery({
    queryKey: ["help", id],
    queryFn: () => request("GET", `/api/knowledge/documents/${encodeURIComponent(id)}`),
  });

  if (!document) {
    return error ? <ErrorMessage error={error} /> : <p>Loading...</p>;
  }
  return (
    <>
      <title>{`${document.title} | Kadai`}</title>
      <p>
        <Link to="/help">Help</Link> / {document.title}
      </p>
      <h1>{document.title}</h1>
      {document.sections.map((section, index) => (
        <section key={index}>
          {section.title && <h2>{section.title}</h2>}
          <p className="help-text">{section.text}</p>
        </section>
      ))}
    </>
  );
}
