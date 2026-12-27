import { useQueryClient } from "@tanstack/react-query";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { useAdminChange } from "./adminHooks.js";
import { markSaved, markUnsaved, PanelHead } from "./SidePanel.jsx";

/**
 * The form in the side panel, for a new category and for a new name.
 * @param {{category: {id: number, name: string} | null, close: () => void, onSaved: (text: string) => void}} props
 *   category: null for a new one
 */
export function CategoryForm({ category, close, onSaved }) {
  const queryClient = useQueryClient();
  const save = useAdminChange(category ? "PUT" : "POST", `/api/admin/categories${category ? `/${category.id}` : ""}`);

  function submit(event) {
    event.preventDefault();
    const form = event.target;
    save.mutate(
      { name: new FormData(form).get("name") },
      {
        onSuccess: ({ name }) => {
          queryClient.invalidateQueries({ queryKey: ["admin", "categories"] });
          onSaved(category ? `${category.name} is now ${name}.` : `${name} is ready. Now you can choose it for a product.`);
          markSaved(form);
          close();
        },
      },
    );
  }

  return (
    <>
      <PanelHead title={category ? "Change the name" : "New category"} close={close} />
      <form className="panel-form" onSubmit={submit} onInput={markUnsaved}>
        <div className="panel-body">
          <div className="panel-box">
            <Field label="Name" name="name" maxLength={50} defaultValue={category?.name} error={save.error?.fieldErrors?.name}
              data-focus />
            <p className="quiet">When the category has products, its name cannot change any more.</p>
          </div>
        </div>
        <footer className="panel-foot">
          <ErrorMessage error={save.error} />
          <button type="button" className="button button-white" onClick={close}>
            Cancel
          </button>
          <button className="button" disabled={save.isPending}>
            Save
          </button>
        </footer>
      </form>
    </>
  );
}
