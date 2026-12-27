import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useCategories } from "./adminHooks.js";
import { readSpecifications, writeSpecifications } from "./productTexts.js";

/** The fields that a new product and an existing product have in common. */
export function DetailsFields({ product, errors = {} }) {
  const { data: categories, error } = useCategories();

  if (!categories) {
    return error ? <ErrorMessage error={error} /> : <Loading shape="text" />;
  }
  return (
    <>
      <Field label="Name" name="name" maxLength={200} defaultValue={product?.name} error={errors.name} />
      <Field as="textarea" label="Description" name="description" rows={3} maxLength={2000}
        defaultValue={product?.description} error={errors.description} />
      <Field label="Brand" name="brand" maxLength={100} defaultValue={product?.brand} error={errors.brand} />
      <Field as="select" label="Category" name="categoryId" defaultValue={product?.categoryId} error={errors.categoryId}>
        {categories.map((category) => (
          <option key={category.id} value={category.id}>
            {category.name}
          </option>
        ))}
      </Field>
      <Field as="textarea" label="Specifications, one on each line" name="specifications" rows={5} required={false}
        placeholder="Weight: 1.3 kg" defaultValue={writeSpecifications(product?.attributes ?? {})} />
    </>
  );
}

/**
 * Reads the values of these fields.
 * @param {FormData} form
 */
export function readDetails(form) {
  return {
    name: form.get("name"),
    description: form.get("description"),
    brand: form.get("brand"),
    categoryId: Number(form.get("categoryId")),
    attributes: readSpecifications(form.get("specifications")),
  };
}
