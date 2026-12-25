import { useState } from "react";
import { useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { useAdminChange } from "./adminHooks.js";
import { DetailsFields, readDetails } from "./DetailsFields.jsx";

export function NewProductPage() {
  const navigate = useNavigate();
  const [textError, setTextError] = useState(null);
  const create = useAdminChange("POST", "/api/admin/products", (product) =>
    navigate(`/admin/products/${product.id}`, { replace: true }),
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
      <Breadcrumb links={[{ to: "/admin/products", text: "Products" }]} current={"Add product"} />
      <h1>Add product</h1>
      <p>A new product is a draft. Customers see it after you publish it.</p>
      <form className="admin-form" onSubmit={submit}>
        <Field label="Model number" name="sku" maxLength={50} placeholder="LAP-1042" error={errors?.sku} />
        <DetailsFields errors={errors} />
        <Field label="Price in rupees, tax included" name="price" type="number" min="0.01" step="0.01" error={errors?.price} />
        <ErrorMessage error={textError ?? create.error} />
        <button className="button" disabled={create.isPending}>
          Save as draft
        </button>
      </form>
    </>
  );
}
