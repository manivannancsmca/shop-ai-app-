import { useState } from "react";
import { useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useAdminDocument, useDocumentChange, useIsDocumentInSearch } from "./adminHooks.js";
import { DocumentFields } from "./DocumentFields.jsx";
import { documentStatus } from "./documentTexts.js";

/** Like EditProductPage: every change sends the version, so two admins cannot overwrite each other. */
export function EditDocumentPage() {
  const { id } = useParams();
  const { data, error } = useAdminDocument(id);

  if (!data) {
    return error ? <ErrorMessage error={error} /> : <Loading />;
  }
  return (
    <>
      <title>{`${data.document.title} | Kadai admin`}</title>
      <Breadcrumb links={[{ to: "/admin/documents", text: "Help documents" }]} current={`Version ${data.document.version}`} />
      <h1>{data.document.title}</h1>
      <EditForm document={data.document} text={data.text} />
    </>
  );
}

function EditForm({ document, text }) {
  const [isChanged, setIsChanged] = useState(false);
  const save = useDocumentChange("PUT", document);

  function submit(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    save.mutate(
      { version: document.version, title: form.get("title"), text: form.get("text") },
      { onSuccess: () => setIsChanged(false) },
    );
  }

  return (
    <div className="checkout-layout">
      <form className="card" onSubmit={submit} onChange={() => setIsChanged(true)}>
        <DocumentFields title={document.title} text={text} errors={save.error?.fieldErrors} />
        <ErrorWithReload error={save.error} />
        {save.isSuccess && !isChanged && <p role="status">Saved.</p>}
        <button className="button" disabled={save.isPending}>
          Save
        </button>
      </form>
      <aside>
        <StatusBox document={document} isChanged={isChanged} />
      </aside>
    </div>
  );
}

function StatusBox({ document, isChanged }) {
  const publish = useDocumentChange("POST", document, "/publish");
  const unpublish = useDocumentChange("POST", document, "/unpublish");
  const isPublished = document.publishedVersion !== null;
  const canPublish = document.publishedVersion !== document.version;

  return (
    <div className="summary">
      <h2>{documentStatus(document)}</h2>
      <SearchState document={document} />
      <ErrorWithReload error={publish.error ?? unpublish.error} />
      {isChanged && <p>Save your text before you publish it.</p>}
      {canPublish && (
        <button className="button" disabled={publish.isPending || isChanged}
          onClick={() => publish.mutate({ version: document.version })}>
          Publish version {document.version}
        </button>
      )}
      {isPublished && (
        <button className="button button-white" disabled={unpublish.isPending}
          onClick={() => unpublish.mutate({ version: document.version })}>
          Hide from customers
        </button>
      )}
      {isPublished && <p className="quiet">The address of the page is /help/{document.id}</p>}
    </div>
  );
}

function SearchState({ document }) {
  const isInSearch = useIsDocumentInSearch(document);
  return (
    <p role="status">
      {isInSearch ? "Ask Kadai is up to date." : "Ask Kadai gets the change in a few seconds, if the AI is running..."}
    </p>
  );
}

function ErrorWithReload({ error }) {
  return (
    <>
      <ErrorMessage error={error} />
      {error?.code === "STALE_VERSION" && (
        <p>
          <button type="button" className="link-button" onClick={() => window.location.reload()}>
            Load the document again
          </button>
        </p>
      )}
    </>
  );
}
