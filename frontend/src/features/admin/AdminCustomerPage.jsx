import { Link, useParams, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDate, formatDateTime } from "../../shared/formatters.js";
import { useAdminChange, useAdminList, useCustomer } from "./adminHooks.js";
import { OrderTable } from "./OrderTable.jsx";
import { PageButtons } from "./PageButtons.jsx";

export function AdminCustomerPage() {
  const { id } = useParams();
  const { data: customer, error } = useCustomer(id);

  if (!customer) {
    return error ? <ErrorMessage error={error} /> : <p>Loading...</p>;
  }
  return (
    <>
      <title>{`${customer.fullName} | Kadai admin`}</title>
      <p>
        <Link to="/admin/customers">Customers</Link> / {customer.fullName}
      </p>
      <h1>{customer.fullName}</h1>
      <p className="quiet">
        {customer.email}
        {customer.createdAt && `, customer since ${formatDate(customer.createdAt)}`}
      </p>
      <div className="checkout-layout">
        <section>
          <h2>Orders</h2>
          <CustomerOrders customerId={customer.id} />
          <p>
            <Link to={`/admin/payments?customerId=${customer.id}`}>Payments of this customer</Link>
          </p>
        </section>
        <aside>
          {/* "key" makes a new form after each change, so an old reason or error is gone */}
          {customer.blockedAt ? (
            <Blocked key={customer.version} customer={customer} />
          ) : (
            <BlockForm key={customer.version} customer={customer} />
          )}
        </aside>
      </div>
    </>
  );
}

/** The orders come from another service than the customer. If it is down, the rest of the page still works. */
function CustomerOrders({ customerId }) {
  const [params] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/orders", `customerId=${customerId}&page=${params.get("page") ?? 0}`);
  return (
    <>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>This customer has no orders.</p>}
      {data?.orders.length > 0 && <OrderTable orders={data.orders} />}
      {data && <PageButtons list={data} />}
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
    <form className="summary" onSubmit={submit}>
      <h2>Block this customer</h2>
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
      <h2>Blocked</h2>
      <p>Since {formatDateTime(customer.blockedAt)}</p>
      <p className="review-text">{customer.blockReason}</p>
      <ErrorMessage error={unblock.error} />
      <button className="button" disabled={unblock.isPending} onClick={() => unblock.mutate({ version: customer.version })}>
        Unblock customer
      </button>
    </div>
  );
}
