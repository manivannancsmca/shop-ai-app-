import { useRef } from "react";
import { Field } from "../../shared/Field.jsx";

/** Title and text. A file is only read in the browser: its text goes into the text field. */
export function DocumentFields({ title, text, errors }) {
  const fields = useRef(null);

  async function readFile(event) {
    const file = event.target.files[0];
    if (file) {
      fields.current.querySelector("textarea").value = await file.text();
    }
  }

  return (
    <div ref={fields} className="panel-box document-fields">
      <Field label="Title" name="title" maxLength={150} defaultValue={title} error={errors?.title} />
      <Field label="Take the text from a file (.md or .txt)" type="file" accept=".md,.txt" required={false}
        onChange={readFile} />
      <Field as="textarea" label="Text" name="text" rows={8} maxLength={50000} defaultValue={text}
        error={errors?.text} />
      <p className="quiet">Start a heading with ##, for example: ## Opened products. Write one topic below each heading.</p>
    </div>
  );
}
