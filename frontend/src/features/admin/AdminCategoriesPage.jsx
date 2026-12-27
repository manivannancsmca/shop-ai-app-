import { useState } from "react";
import { Link } from "react-router";
import { useCategories } from "./adminHooks.js";
import { CategoryForm } from "./CategoryForm.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { SidePanel } from "./SidePanel.jsx";

/** All categories. A new one is in the shop as soon as it has a product for sale. */
export function AdminCategoriesPage() {
  const address = useListAddress();
  const { data: categories, error } = useCategories();
  const [panel, setPanel] = useState(null); // "new", or the category that gets a new name
  const [saved, setSaved] = useState("");

  function open(next) {
    setSaved("");
    setPanel(next);
  }

  return (
    <div className="list-page">
      <title>Categories | Kadai admin</title>
      <div className="ai-head delivery-head">
        <div>
          <h1>Categories</h1>
          {!saved && (
            <p className="quiet ai-note">
              Customers see a new category when it has a product for sale. You can change a name only while the category has no products.
            </p>
          )}
          <p className="ai-note saved-note" role="status">
            {saved}
          </p>
        </div>
        <button className="button" onClick={() => open("new")}>
          New category
        </button>
      </div>
      <ListBox name="Categories" total={categories?.length} error={error} address={address} emptyText="There are no categories yet.">
        {/* tabIndex: the keyboard can scroll the list */}
        <div className="table-box row-list category-rows" tabIndex={0} role="group" aria-label="Categories">
          <table>
            <thead>
              <tr>
                <th>Name</th>
                <th>Products</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {categories?.map((category) => (
                <CategoryRow key={category.id} category={category} onRename={open} />
              ))}
            </tbody>
          </table>
        </div>
      </ListBox>
      {panel && (
        <SidePanel label={panel === "new" ? "New category" : "Change the name"} isNarrow onClosed={() => setPanel(null)}>
          {(close) => <CategoryForm category={panel === "new" ? null : panel} close={close} onSaved={setSaved} />}
        </SidePanel>
      )}
    </div>
  );
}

function CategoryRow({ category, onRename }) {
  const { name, products } = category;
  return (
    <tr>
      <td>
        <strong>{name}</strong>
      </td>
      <td>{products === 0 ? <span className="quiet">None</span> : products}</td>
      <td>
        {products === 0 ? (
          <button className="link-button" aria-label={`Change the name of ${name}`} onClick={() => onRename(category)}>
            Change the name
          </button>
        ) : (
          <Link to={`/admin/products?q=${encodeURIComponent(name)}`} aria-label={`Show the products of ${name}`}>
            Show the products
          </Link>
        )}
      </td>
    </tr>
  );
}
