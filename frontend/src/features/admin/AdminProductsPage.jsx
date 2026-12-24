import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { PageButtons } from "./PageButtons.jsx";
import { ProductStock } from "./ProductStock.jsx";
import { PRODUCT_STATUS_TITLES, PRODUCT_STATUS_TONES } from "./productTexts.js";

export function AdminProductsPage() {
  const [params, setParams] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/products", params);
  const text = params.get("q") ?? "";
  const status = params.get("status") ?? "";

  function search(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    const next = new URLSearchParams();
    if (form.get("q")) next.set("q", form.get("q"));
    if (form.get("status")) next.set("status", form.get("status"));
    setParams(next);
  }

  return (
    <>
      <title>Products | Kadai admin</title>
      <div className="section-title">
        <h1>Products</h1>
        <Link className="button" to="/admin/products/new">
          Add product
        </Link>
      </div>
      {/* "key" makes new inputs when the address changes, so they always show the current search */}
      <form key={text + status} className="admin-filters" onSubmit={search}>
        <Field label="Find a product" name="q" type="search" placeholder="Name or model number" defaultValue={text}
          required={false} />
        <Field as="select" label="Status" name="status" defaultValue={status} required={false}>
          <option value="">All</option>
          {Object.entries(PRODUCT_STATUS_TITLES).map(([value, title]) => (
            <option key={value} value={value}>
              {title}
            </option>
          ))}
        </Field>
        <button className="button">Find</button>
      </form>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>We found no products.</p>}
      {data?.products.length > 0 && <ProductTable products={data.products} />}
      {data && <PageButtons list={data} />}
    </>
  );
}

function ProductTable({ products }) {
  // Products and stock come from two services, so we put them together here
  const ids = products.map((product) => product.id).join(",");
  const { data: stock, error } = useAdminList("/api/admin/stock/products", `productIds=${ids}`);

  return (
    <>
      <ErrorMessage error={error} />
      <div className="table-box">
        <table>
          <thead>
            <tr>
              <th>Product</th>
              <th className="number">Price</th>
              <th className="number">Available</th>
              <th className="number">Reserved</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {products.map((product) => (
              <tr key={product.id}>
                <td>
                  <Link to={`/admin/products/${product.id}`}>{product.name}</Link>
                  <p className="quiet">{product.sku}</p>
                </td>
                <td className="number">{formatPrice(product.price, product.currency)}</td>
                <ProductStock item={stock?.find((item) => item.productId === product.id)} />
                <td>
                  <Badge tone={PRODUCT_STATUS_TONES[product.status]}>{PRODUCT_STATUS_TITLES[product.status]}</Badge>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}
