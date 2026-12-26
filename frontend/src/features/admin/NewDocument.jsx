import { useLocation, useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { useAdminChange } from "./adminHooks.js";
import { DocumentFields } from "./DocumentFields.jsx";
import { markUnsaved, PanelHead } from "./SidePanel.jsx";

/** After saving, the same panel shows the new document, so the admin can publish it. */
export function NewDocument({ close }) {
  const navigate = useNavigate();
  const { search, state } = useLocation();
  const create = useAdminChange("POST", "/api/admin/knowledge/documents", (document) =>
    navigate({ pathname: `/admin/documents/${document.id}`, search }, { replace: true, state, preventScrollReset: true }),
  );

  function submit(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    create.mutate({ title: form.get("title"), text: form.get("text") });
  }

  return (
    <>
      <title>Add document | Kadai admin</title>
      <PanelHead title="Add document" close={close}>
        <p className="quiet">A new document is a draft. Customers and Ask Kadai see it after you publish it.</p>
      </PanelHead>
      <form className="panel-form document-form" onSubmit={submit} onInput={markUnsaved}>
        <div className="panel-body">
          <DocumentFields errors={create.error?.fieldErrors} />
        </div>
        <footer className="panel-foot">
          <ErrorMessage error={create.error} />
          <button type="button" className="button button-white" onClick={close}>
            Cancel
          </button>
          <button className="button" disabled={create.isPending}>
            Save draft
          </button>
        </footer>
      </form>
    </>
  );
}
