import { Link } from "react-router";
import { useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { documentStatus } from "./documentTexts.js";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";

const TABS = [["", "All"], ["PUBLISHED", "Published"], ["CHANGED", "Changed"], ["HIDDEN", "Not published"]];

export function AdminDocumentsPage() {
  const address = useListAddress();
  const { data, error } = useAdminList("/api/admin/knowledge/documents");
  // There are only a few documents and the server sends all of them, so we search here
  const words = address.text.toLowerCase().split(/\s+/);
  const documents = data?.filter((document) =>
    words.every((word) => document.title.toLowerCase().includes(word)) &&
    (!address.status || address.status === readTab(document)));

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
      <ListBox name="Documents" total={documents?.length} error={error} address={address} tabs={TABS}
        placeholder="Title of the document" emptyText="There are no documents here.">
        <div className="table-box row-list document-list">
          <table>
            <thead>
              <tr>
                <th>Document</th>
                <th className="number">Version</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {documents?.map((document) => (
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
      </ListBox>
    </>
  );
}

function readTab({ version, publishedVersion }) {
  if (publishedVersion === null) return "HIDDEN";
  return publishedVersion === version ? "PUBLISHED" : "CHANGED";
}
