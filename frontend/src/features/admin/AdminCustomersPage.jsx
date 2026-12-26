import { useOutlet } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate } from "../../shared/formatters.js";
import { useCustomers } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { TableHead } from "./TableHead.jsx";
import { PanelLink } from "./RoutePanel.jsx";

const TABS = [["", "All"], ["true", "Blocked"]];

const COLUMNS = [
  { title: "Customer", sort: "fullName", kind: "text" },
  { title: "Email", sort: "email", kind: "text" },
  { title: "Since", sort: "createdAt", kind: "date" },
  { title: "Account" },
];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminCustomersPage() {
  const panel = useOutlet(); // one customer, see CustomerPanel.jsx
  const address = useListAddress();
  const { params, text, page, size } = address;
  const blocked = params.get("blocked") === "true" ? "true" : "";
  const { data, error, isPlaceholderData } = useCustomers(text, Boolean(blocked), page, size, address.options);

  return (
    <div className="list-page">
      {panel ?? <title>Customers | Kadai admin</title>}
      <div className="ai-head">
        <h1>Customers</h1>
      </div>
      <ListBox name="Customers" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={TABS} tabName="blocked"
        days="Since" columns={COLUMNS}
        list={data} placeholder="Name or email" emptyText="There are no customers here.">
        <CustomerRows address={address} customers={data?.customers} isOld={isPlaceholderData} />
      </ListBox>
    </div>
  );
}

function CustomerRows({ address, customers, isOld }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list customer-list" tabIndex={0} role="group" aria-label="Customers" aria-busy={isOld}>
      <table>
        <TableHead columns={COLUMNS} address={address} />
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
