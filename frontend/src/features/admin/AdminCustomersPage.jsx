import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate } from "../../shared/formatters.js";
import { useCustomers } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";

const TABS = [["", "All"], ["true", "Blocked"]];

export function AdminCustomersPage() {
  const { params, text, page, size, change, clear } = useListAddress();
  const blocked = params.get("blocked") === "true" ? "true" : "";
  const { data, error, isPlaceholderData } = useCustomers(text, Boolean(blocked), page, size);

  return (
    <>
      <title>Customers | Kadai admin</title>
      <h1>Customers</h1>
      <section className="card list-box">
        <div className="list-tools">
          <ListSearch name="Customers" placeholder="Name or email" text={text}
            onSearch={(q) => change({ q }, { replace: true })} />
          <ListTabs tabs={TABS} chosen={blocked} onChoose={(tab) => change({ blocked: tab })} />
        </div>
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {data && !isPlaceholderData && `${data.total} customers found`}
        </p>
        {data?.customers.length > 0 && <CustomerRows customers={data.customers} isOld={isPlaceholderData} />}
        {data?.customers.length === 0 && !isPlaceholderData && (
          <div className="list-message">
            <p>{text ? `We found no customers for "${text}".` : "There are no customers here."}</p>
            {(text || blocked || params.has("page")) && (
              <button className="button button-white" onClick={clear}>
                Show all customers
              </button>
            )}
          </div>
        )}
        {data?.customers.length > 0 && (
          <PageNumbers list={data} onPage={(number) => change({ page: number })}
            onSize={(rows) => change({ size: rows })} />
        )}
      </section>
    </>
  );
}

function CustomerRows({ customers, isOld }) {
  return (
    <div className="table-box row-list customer-list" aria-busy={isOld}>
      <table>
        <thead>
          <tr>
            <th>Customer</th>
            <th>Email</th>
            <th>Since</th>
            <th>Account</th>
          </tr>
        </thead>
        <tbody>
          {customers.map((customer) => (
            <tr key={customer.id}>
              <td>
                <div className="customer-cell">
                  <span className="avatar" aria-hidden="true">
                    {[...customer.fullName.trim()][0]?.toUpperCase()}
                  </span>
                  <Link to={`/admin/customers/${customer.id}`}>{customer.fullName}</Link>
                </div>
              </td>
              <td>{customer.email}</td>
              <td>{customer.createdAt ? formatDate(customer.createdAt) : "-"}</td>
              <td>
                {customer.blockedAt ? <Badge tone="error">Blocked</Badge> : <Badge tone="success">Active</Badge>}
                {customer.blockedAt && <p className="quiet reason">{customer.blockReason}</p>}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
