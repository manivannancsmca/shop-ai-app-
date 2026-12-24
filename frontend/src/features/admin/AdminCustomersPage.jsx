import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDate } from "../../shared/formatters.js";
import { useCustomers } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { PageButtons } from "./PageButtons.jsx";

export function AdminCustomersPage() {
  const [params, setParams] = useSearchParams();
  const text = params.get("q") ?? "";
  const onlyBlocked = params.get("blocked") === "true";
  const { data, error } = useCustomers(text, onlyBlocked, Number(params.get("page") ?? 0));

  function search(event) {
    event.preventDefault();
    const form = new FormData(event.target);
    const next = new URLSearchParams();
    if (form.get("q")) next.set("q", form.get("q"));
    if (form.get("blocked")) next.set("blocked", form.get("blocked"));
    setParams(next);
  }

  return (
    <>
      <title>Customers | Kadai admin</title>
      <h1>Customers</h1>
      {/* "key" makes new inputs when the address changes, so they always show the current search */}
      <form key={text + onlyBlocked} className="admin-filters" onSubmit={search}>
        <Field label="Find a customer" name="q" type="search" placeholder="Name or email" maxLength={200}
          defaultValue={text} required={false} />
        <Field as="select" label="Show" name="blocked" defaultValue={onlyBlocked ? "true" : ""} required={false}>
          <option value="">All customers</option>
          <option value="true">Only blocked</option>
        </Field>
        <button className="button">Find</button>
      </form>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>We found no customers.</p>}
      {data?.customers.length > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Customer</th>
                <th>Since</th>
                <th>Account</th>
              </tr>
            </thead>
            <tbody>
              {data.customers.map((customer) => (
                <tr key={customer.id}>
                  <td>
                    <Link to={`/admin/customers/${customer.id}`}>{customer.fullName}</Link>
                    <p className="quiet">{customer.email}</p>
                  </td>
                  <td>{customer.createdAt ? formatDate(customer.createdAt) : "-"}</td>
                  <td>
                    {customer.blockedAt ? <Badge tone="error">Blocked</Badge> : <Badge tone="success">Active</Badge>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {data && <PageButtons list={data} />}
    </>
  );
}
