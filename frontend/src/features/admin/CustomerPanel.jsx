import { useState } from "react";
import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDate, formatDateTime } from "../../shared/formatters.js";
import { Loading } from "../../shop/Loading.jsx";
import { SectionTitle } from "../../shop/SectionTitle.jsx";
import { useAdminChange, useAdminList, useCustomer } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { OrderTable } from "./OrderTable.jsx";
import { PageNumbers } from "./PageNumbers.jsx";
import { RoutePanel } from "./RoutePanel.jsx";
import { markUnsaved, PanelHead } from "./SidePanel.jsx";

/** /admin/customers/7: a panel over the customer list. */
export function CustomerPanel() {
  const { id } = useParams();
  return (
    <RoutePanel label="Customer" list="/admin/customers">
      {(close) => <Customer key={id} id={id} close={close} />}
    </RoutePanel>
  );
}

function Customer({ id, close }) {
  const { data: customer, error } = useCustomer(id);
  return (
    <>
      <title>{`${customer?.fullName ?? "Customer"} | Kadai admin`}</title>
      <PanelHead title={customer?.fullName ?? "Customer"} close={close}>
        {customer && (
          <p className="quiet">
            {customer.email}
            {customer.createdAt && `, customer since ${formatDate(customer.createdAt)}`}
            {customer.blockedAt ? <Badge tone="error">Blocked</Badge> : <Badge tone="success">Active</Badge>}
          </p>
        )}
      </PanelHead>
      <div className="panel-body">
        {!customer && (error ? <ErrorMessage error={error} /> : <Loading shape="text" />)}
        {customer && (
          <div className="customer-panel">
            {customer.blockedAt && <Blocked customer={customer} />}
            <section className="panel-box">
              <SectionTitle title="Orders" to={`/admin/payments?customerId=${customer.id}`} linkText="Payments of this customer" />
              <CustomerOrders customerId={customer.id} />
              {!customer.blockedAt && (
                <p>
                  <Link to={`/admin/coupons?for=${customer.id}`}>Create a coupon for this customer</Link>
                </p>
              )}
            </section>
            {!customer.blockedAt && <BlockForm customer={customer} />}
          </div>
        )}
      </div>
    </>
  );
}

/** The orders come from another service than the customer. If it is down, the rest of the page still works. */
function CustomerOrders({ customerId }) {
  // Not in the address: the page number there belongs to the list of the customers
  const [{ page, size }, setRows] = useState({ page: 0, size: 10 });
  const { data, error } = useAdminList("/api/admin/orders", new URLSearchParams({ customerId, page, size }));
  return (
    <>
      <ErrorMessage error={error} />
      {!data && !error && <Loading shape="table" count={3} />}
      {data?.total === 0 && <p>This customer has no orders.</p>}
      {data?.orders.length > 0 && <OrderTable orders={data.orders} />}
      {data?.orders.length > 0 && (
        <PageNumbers list={data} onChange={(changes) => setRows({ page, size, ...changes })} />
      )}
    </>
  );
}

function BlockForm({ customer }) {
  const block = useAdminChange("POST", `/api/admin/customers/${customer.id}/block`);

  function submit(event) {
    event.preventDefault();
    block.mutate({ version: customer.version, reason: new FormData(event.target).get("reason") });
  }

  return (
    <form className="panel-box" onSubmit={submit} onInput={markUnsaved}>
      <h3>Block this customer</h3>
      <p>The customer cannot sign in any more. A page that is open now can still work for up to 15 minutes.</p>
      <Field as="textarea" label="Why? Only admins read this" name="reason" rows={3} maxLength={300}
        error={block.error?.fieldErrors?.reason} />
      <ErrorMessage error={block.error} />
      <button className="button button-red" disabled={block.isPending}>
        Block customer
      </button>
      <p className="quiet">Open orders stay as they are. You can cancel them one by one.</p>
    </form>
  );
}

function Blocked({ customer }) {
  const unblock = useAdminChange("POST", `/api/admin/customers/${customer.id}/unblock`);
  return (
    <div className="notice">
      <h3>Blocked</h3>
      <p>Since {formatDateTime(customer.blockedAt)}</p>
      <p className="review-text">{customer.blockReason}</p>
      <ErrorMessage error={unblock.error} />
      <button className="button" disabled={unblock.isPending} onClick={() => unblock.mutate({ version: customer.version })}>
        Unblock customer
      </button>
    </div>
  );
}
