import { useOutlet } from "react-router";
import { useAdminList } from "./adminHooks.js";
import { DocumentStatus } from "./DocumentStatus.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { PanelLink } from "./RoutePanel.jsx";

const TABS = [["", "All"], ["PUBLISHED", "Published"], ["CHANGED", "Changed"], ["HIDDEN", "Not published"]];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminDocumentsPage() {
  const panel = useOutlet(); // a document, or the form for a new one. See DocumentPanel.jsx
  const address = useListAddress();
  const { data, error } = useAdminList("/api/admin/knowledge/documents");
  // There are only a few documents and the server sends all of them, so we search here
  const words = address.text.toLowerCase().split(/\s+/);
  const documents = data?.filter((document) =>
    words.every((word) => document.title.toLowerCase().includes(word)) &&
    (!address.status || address.status === readTab(document)));

  return (
    <div className="list-page">
      {panel ?? <title>Help documents | Kadai admin</title>}
      <div className="ai-head">
        <div>
          <h1>Help documents</h1>
          <p className="quiet ai-note">Customers read them on the help pages. Ask Kadai uses them for its answers.</p>
        </div>
        <ListSearch name="Documents" placeholder="Title of the document" text={address.text}
          onSearch={(q) => address.change({ q }, { replace: true })} />
        <PanelLink className="button" to="/admin/documents/new">
          Add document
        </PanelLink>
      </div>
      <ListBox name="Documents" total={documents?.length} error={error} address={address} tabs={TABS}
        emptyText="There are no documents here.">
        {/* tabIndex: the keyboard can scroll the list */}
        <div key={address.params.toString()} className="table-box row-list document-list" tabIndex={0} role="group"
          aria-label="Help documents">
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
                <tr key={document.id} title={document.title}>
                  <td>
                    <PanelLink to={`/admin/documents/${document.id}`}>{document.title}</PanelLink>
                  </td>
                  <td className="number">{document.version}</td>
                  <td>
                    <DocumentStatus document={document} />
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </ListBox>
    </div>
  );
}

function readTab({ version, publishedVersion }) {
  if (publishedVersion === null) return "HIDDEN";
  return publishedVersion === version ? "PUBLISHED" : "CHANGED";
}
