import { useParams } from "react-router";
import { EditDocument } from "./EditDocument.jsx";
import { NewDocument } from "./NewDocument.jsx";
import { RoutePanel } from "./RoutePanel.jsx";

/** /admin/documents/new and /admin/documents/7: a panel over the list of the help documents. */
export function DocumentPanel() {
  const { id } = useParams();
  return (
    <RoutePanel label={id === "new" ? "Add document" : "Document"} list="/admin/documents">
      {(close) => (id === "new" ? <NewDocument close={close} /> : <EditDocument key={id} id={id} close={close} />)}
    </RoutePanel>
  );
}
