import { useState } from "react";
import { useLocation, useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { useAdminChange } from "./adminHooks.js";
import { DetailsFields, readDetails } from "./DetailsFields.jsx";
import { markUnsaved, PanelHead } from "./SidePanel.jsx";

/** After saving, the same panel shows the new product, so the admin can add a photo and publish it. */
export function NewProduct({ close }) {
  const navigate = useNavigate();
  const { search, state } = useLocation();
  const [textError, setTextError] = useState(null);
  const create = useAdminChange("POST", "/api/admin/products", (product) =>
    navigate({ pathname: `/admin/products/${product.id}`, search }, { replace: true, state, preventScrollReset: true }),
  );
  const errors = create.error?.fieldErrors;

  function submit(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    try {
      create.mutate({ sku: form.get("sku"), price: Number(form.get("price")), ...readDetails(form) });
      setTextError(null);
    } catch (error) {
      setTextError(error); // a wrong line in the specifications
    }
  }

  return (
    <>
      <title>Add product | Kadai admin</title>
      <PanelHead title="Add product" close={close}>
        <p className="quiet">A new product is a draft. Customers see it after you publish it.</p>
      </PanelHead>
      <form className="panel-form" onSubmit={submit} onInput={markUnsaved}>
        <div className="panel-body">
          <div className="panel-box panel-fields">
            <Field label="Model number" name="sku" maxLength={50} placeholder="LAP-1042" error={errors?.sku} />
            <Field label="Price in rupees, tax included" name="price" type="number" min="0.01" step="0.01"
              error={errors?.price} />
            <DetailsFields errors={errors} />
          </div>
        </div>
        <footer className="panel-foot">
          <ErrorMessage error={textError ?? create.error} />
          <button type="button" className="button button-white" onClick={close}>
            Cancel
          </button>
          <button className="button" disabled={create.isPending}>
            Save as draft
          </button>
        </footer>
      </form>
    </>
  );
}
