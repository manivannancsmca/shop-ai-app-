import { useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { useAdminChange } from "./adminHooks.js";
import { DocumentFields } from "./DocumentFields.jsx";

export function NewDocumentPage() {
  const navigate = useNavigate();
  const create = useAdminChange("POST", "/api/admin/knowledge/documents", (document) =>
    navigate(`/admin/documents/${document.id}`),
  );

  function submit(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    create.mutate({ title: form.get("title"), text: form.get("text") });
  }

  return (
    <>
      <title>Add document | Kadai admin</title>
      <Breadcrumb links={[{ to: "/admin/documents", text: "Help documents" }]} current={"Add document"} />
      <h1>Add document</h1>
      <form className="admin-form" onSubmit={submit}>
        <DocumentFields errors={create.error?.fieldErrors} />
        <ErrorMessage error={create.error} />
        <button className="button" disabled={create.isPending}>
          Save draft
        </button>
      </form>
    </>
  );
}
