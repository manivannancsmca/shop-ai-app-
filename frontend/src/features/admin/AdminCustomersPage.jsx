import { useOutlet } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate } from "../../shared/formatters.js";
import { useCustomers } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";
import { PanelLink } from "./RoutePanel.jsx";

const TABS = [["", "All"], ["true", "Blocked"]];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminCustomersPage() {
  const panel = useOutlet(); // one customer, see CustomerPanel.jsx
  const { params, text, page, size, change, clear } = useListAddress();
  const blocked = params.get("blocked") === "true" ? "true" : "";
  const { data, error, isPlaceholderData } = useCustomers(text, Boolean(blocked), page, size);

  return (
    <div className="list-page">
      {panel ?? <title>Customers | Kadai admin</title>}
      <div className="ai-head">
        <h1>Customers</h1>
        <ListSearch name="Customers" placeholder="Name or email" text={text}
          onSearch={(q) => change({ q }, { replace: true })} />
      </div>
      <section className="card list-box">
        <div className="list-tools only-tabs">
          <ListTabs tabs={TABS} chosen={blocked} onChoose={(tab) => change({ blocked: tab })} />
        </div>
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {data && !isPlaceholderData && `${data.total} customers found`}
        </p>
        {data?.customers.length > 0 && (
          <CustomerRows key={params.toString()} customers={data.customers} isOld={isPlaceholderData} />
        )}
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
    </div>
  );
}

function CustomerRows({ customers, isOld }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list customer-list" tabIndex={0} role="group" aria-label="Customers" aria-busy={isOld}>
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
            // The link covers the row, so only a title on the row can show the texts that are cut
            <tr key={customer.id} title={[customer.fullName, customer.email, customer.blockReason].filter(Boolean).join("\n")}>
              <td>
                <div className="customer-cell">
                  <span className="avatar" aria-hidden="true">
                    {[...customer.fullName.trim()][0]?.toUpperCase()}
                  </span>
                  <PanelLink to={`/admin/customers/${customer.id}`}>{customer.fullName}</PanelLink>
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
