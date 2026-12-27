import { useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useAdminDocument, useDocumentChange, useIsDocumentInSearch } from "./adminHooks.js";
import { DocumentFields } from "./DocumentFields.jsx";
import { DocumentStatus } from "./DocumentStatus.jsx";
import { markSaved, markUnsaved, PanelHead } from "./SidePanel.jsx";

/** Like EditProduct: every change sends the version, so two admins cannot overwrite each other. */
export function EditDocument({ id, close }) {
  const { data, error } = useAdminDocument(id);
  const title = data?.document.title ?? "Document";
  return (
    <>
      <title>{`${title} | Kadai admin`}</title>
      <PanelHead title={title} close={close}>
        {data && (
          <p className="quiet">
            Version {data.document.version}
            <DocumentStatus document={data.document} />
            {data.document.publishedVersion !== null && (
              <Link to={`/help/${id}`} target="_blank">
                See the help page
              </Link>
            )}
          </p>
        )}
      </PanelHead>
      {data && <EditForm document={data.document} text={data.text} />}
      {!data && <div className="panel-body">{error ? <ErrorMessage error={error} /> : <Loading shape="text" />}</div>}
    </>
  );
}

function EditForm({ document, text }) {
  const [isChanged, setIsChanged] = useState(false);
  const save = useDocumentChange("PUT", document);

  function change(event) {
    markUnsaved(event);
    setIsChanged(true);
  }

  function submit(event) {
    event.preventDefault();
    const form = event.target;
    const fields = new FormData(form);
    const showSaved = () => {
      markSaved(form);
      setIsChanged(false);
    };
    save.mutate({ version: document.version, title: fields.get("title"), text: fields.get("text") }, { onSuccess: showSaved });
  }

  return (
    <form className="panel-form document-form" onSubmit={submit} onInput={change}>
      <div className="panel-body">
        <PublishBox document={document} isChanged={isChanged} />
        <DocumentFields title={document.title} text={text} errors={save.error?.fieldErrors} />
      </div>
      <footer className="panel-foot">
        <ErrorWithReload error={save.error} />
        {save.isSuccess && !isChanged && <p role="status">Saved.</p>}
        <button className="button" disabled={save.isPending}>
          Save
        </button>
      </footer>
    </form>
  );
}

function PublishBox({ document, isChanged }) {
  const publish = useDocumentChange("POST", document, "/publish");
  const unpublish = useDocumentChange("POST", document, "/unpublish");
  const isPublished = document.publishedVersion !== null;
  const canPublish = document.publishedVersion !== document.version;

  return (
    <div className="panel-box status-box">
      {isChanged && canPublish ? <p>Save your text before you publish it.</p> : <SearchState document={document} />}
      <div className="row-actions">
        {isPublished && (
          <button type="button" className="button button-white" disabled={unpublish.isPending}
            onClick={() => unpublish.mutate({ version: document.version })}>
            Hide from customers
          </button>
        )}
        {canPublish && (
          <button type="button" className="button" disabled={publish.isPending || isChanged}
            onClick={() => publish.mutate({ version: document.version })}>
            Publish version {document.version}
          </button>
        )}
      </div>
      <ErrorWithReload error={publish.error ?? unpublish.error} />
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
