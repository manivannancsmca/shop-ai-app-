import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { SectionTitle } from "../../shop/SectionTitle.jsx";
import { useAdminList, useCustomers } from "./adminHooks.js";

/** The answer of the search box at the top. Products and customers come from two services. */
export function AdminSearchPage() {
  const [params] = useSearchParams();
  const text = params.get("q") ?? "";
  const search = encodeURIComponent(text);
  const products = useAdminList("/api/admin/products", `q=${search}`);
  const customers = useCustomers(text, false, 0);

  return (
    <>
      <title>Search | Kadai admin</title>
      <h1>Search: {text}</h1>
      <p className="quiet">For an order, search for its number, for example KD-12.</p>
      <div className="two-cards">
        <section className="card">
          <SectionTitle title="Products" to={`/admin/products?q=${search}`} linkText="All found products" />
          <ErrorMessage error={products.error} />
          {products.data?.total === 0 && <p>We found no products.</p>}
          <ul className="result-list">
            {products.data?.products.slice(0, 5).map((product) => (
              <li key={product.id}>
                <Link to={`/admin/products/${product.id}`}>{product.name}</Link>
                <span>{formatPrice(product.price, product.currency)}</span>
              </li>
            ))}
          </ul>
        </section>
        <section className="card">
          <SectionTitle title="Customers" to={`/admin/customers?q=${search}`} linkText="All found customers" />
          <ErrorMessage error={customers.error} />
          {customers.data?.total === 0 && <p>We found no customers.</p>}
          <ul className="result-list">
            {customers.data?.customers.slice(0, 5).map((customer) => (
              <li key={customer.id}>
                <Link to={`/admin/customers/${customer.id}`}>{customer.fullName}</Link>
                <span className="quiet">{customer.email}</span>
              </li>
            ))}
          </ul>
        </section>
      </div>
    </>
  );
}
