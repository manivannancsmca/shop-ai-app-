import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { documentStatus } from "./documentTexts.js";

export function AdminDocumentsPage() {
  const { data: documents, error } = useAdminList("/api/admin/knowledge/documents");

  return (
    <>
      <title>Help documents | Kadai admin</title>
      <div className="section-title">
        <h1>Help documents</h1>
        <Link className="button" to="/admin/documents/new">
          Add document
        </Link>
      </div>
      <p className="quiet">Customers read them on the help pages. Ask Kadai uses them for its answers.</p>
      <ErrorMessage error={error} />
      {documents?.length === 0 && <p>There are no documents yet.</p>}
      {documents?.length > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Document</th>
                <th className="number">Version</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {documents.map((document) => (
                <tr key={document.id}>
                  <td>
                    <Link to={`/admin/documents/${document.id}`}>{document.title}</Link>
                  </td>
                  <td className="number">{document.version}</td>
                  <td>
                    <Badge tone={documentStatus(document) === "Published" ? "success" : "warning"}>
                      {documentStatus(document)}
                    </Badge>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
