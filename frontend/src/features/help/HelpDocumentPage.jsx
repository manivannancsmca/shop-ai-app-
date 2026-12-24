import { useQuery } from "@tanstack/react-query";
import { useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { request } from "../../shared/httpClient.js";

export function HelpDocumentPage() {
  const { id } = useParams();
  const { data: document, error } = useQuery({
    queryKey: ["help", id],
    queryFn: () => request("GET", `/api/knowledge/documents/${encodeURIComponent(id)}`),
  });

  if (!document) {
    return error ? <ErrorMessage error={error} /> : <Loading />;
  }
  return (
    <>
      <title>{`${document.title} | Kadai`}</title>
      <Breadcrumb links={[{ to: "/", text: "Home" }, { to: "/help", text: "Help" }]} current={document.title} />
      <h1>{document.title}</h1>
      <div className="card help-document">
        {document.sections.map((section, index) => (
          <section key={index}>
            {section.title && <h2>{section.title}</h2>}
            <p className="help-text">{section.text}</p>
          </section>
        ))}
      </div>
    </>
  );
}
