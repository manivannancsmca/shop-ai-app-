import { Link, useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime, formatNumber, formatPrice } from "../../shared/formatters.js";
import { StatusBadge } from "../orders/StatusBadge.jsx";
import { STATUS_TITLES } from "../orders/statusTexts.js";
import { useOrders } from "./adminHooks.js";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";
import { useWaitingWork } from "./waitingWork.js";

const STUCK = "STUCK"; // not a status: the order waits too long for another service
const TABS = [["", "All"], [STUCK, "Stuck"], ...Object.entries(STATUS_TITLES)];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminOrdersPage() {
  const navigate = useNavigate();
  const { params, text, status, page, size, change, clear } = useListAddress();
  const isStuck = params.has("stuck");
  const { data, error, isPlaceholderData } = useOrders({ text, status, isStuck, page, size });

  // The bell has already loaded how many orders wait, so this is no extra call
  const waiting = new Map(useWaitingWork().map(({ link, total }) => [link, total]));
  const tabs = TABS.map(([tab, title]) => {
    const total = waiting.get(tab === STUCK ? "/admin/orders?stuck=true" : `/admin/orders?status=${tab}`);
    return [tab, total > 0 ? <TabTitle title={title} total={total} /> : title];
  });

  function chooseTab(tab) {
    // The stuck orders have no search: there should be only a few
    change(tab === STUCK ? { stuck: "true", status: "", q: "" } : { stuck: "", status: tab });
  }

  /** "KD-12" and Enter opens the order. */
  function openOrder(typed) {
    const orderNumber = typed.match(/^kd-?(\d+)$/i);
    if (orderNumber) navigate(`/admin/orders/${orderNumber[1]}`);
    return Boolean(orderNumber);
  }

  return (
    <div className="list-page">
      <title>Orders | Kadai admin</title>
      <div className="ai-head">
        <h1>Orders</h1>
        <ListSearch name="Orders" placeholder="Order number, customer, mobile, city, product or tracking number"
          text={text} onEnter={openOrder} onSearch={(q) => change({ q, stuck: "" }, { replace: true })} />
      </div>
      <section className="card list-box">
        <div className="list-tools only-tabs">
          <ListTabs tabs={tabs} chosen={isStuck ? STUCK : status} onChoose={chooseTab} />
        </div>
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {data && !isPlaceholderData && `${data.total}${data.hasMore ? " or more" : ""} orders found`}
        </p>
        {data?.orders.length > 0 && <OrderRows key={params.toString()} orders={data.orders} isOld={isPlaceholderData} />}
        {data?.orders.length === 0 && !isPlaceholderData && (
          <div className="list-message">
            <p>{text ? `We found no orders for "${text}".` : "There are no orders here."}</p>
            {(text || status || isStuck || params.has("page")) && (
              <button className="button button-white" onClick={clear}>
                Show all orders
              </button>
            )}
          </div>
        )}
        {data?.orders.length > 0 && (
          <PageNumbers list={data} onPage={(number) => change({ page: number })} onSize={(rows) => change({ size: rows })} />
        )}
      </section>
      {data?.hasMore && <p className="quiet">The search shows the newest {data.total} orders. Write one more word to find older ones.</p>}
    </div>
  );
}

function TabTitle({ title, total }) {
  return (
    <>
      {title} <span className="menu-count">{formatNumber(total)}</span>
    </>
  );
}

function OrderRows({ orders, isOld }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list order-list" tabIndex={0} role="group" aria-label="Orders" aria-busy={isOld}>
      <table>
        <thead>
          <tr>
            <th>Order</th>
            <th>Customer</th>
            <th>Products</th>
            <th>Placed</th>
            <th className="number">Total</th>
            <th>Status</th>
          </tr>
        </thead>
        <tbody>
          {orders.map((order) => (
            <tr key={order.id}>
              <td>
                <Link to={`/admin/orders/${order.id}`}>{order.orderNumber}</Link>
              </td>
              <td title={`${order.address.fullName}, ${order.address.city}`}>
                {order.address.fullName}
                <p className="quiet">{order.address.city}</p>
              </td>
              <td>
                <p className="products" title={order.items.map((item) => item.name).join(", ")}>
                  {order.items.map((item) => item.name).join(", ")}
                </p>
                <p className="quiet">{countPieces(order.items)}</p>
              </td>
              <td>{formatDateTime(order.placedAt)}</td>
              <td className="number">{formatPrice(order.total, order.currency)}</td>
              <td>
                <StatusBadge status={order.status} />
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function countPieces(items) {
  const pieces = items.reduce((sum, item) => sum + item.quantity, 0);
  return pieces === 1 ? "1 piece" : `${pieces} pieces`;
}
