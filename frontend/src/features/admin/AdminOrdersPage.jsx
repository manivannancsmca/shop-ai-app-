import { useNavigate, useOutlet } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { Icon } from "../../shop/Icon.jsx";
import { StatusBadge } from "../orders/StatusBadge.jsx";
import { isOnItsWay, STATUS_TITLES } from "../orders/statusTexts.js";
import { useOrders } from "./adminHooks.js";
import { formatDay } from "./dashboard/texts.js";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";
import { PanelLink } from "./RoutePanel.jsx";
import { useWaitingTabs } from "./waitingTabs.jsx";

const STUCK = "STUCK"; // not a status: the order waits too long for another service
const NO_DELIVERY = { window: "", day: "", time: "" };
const TABS = [["", "All"], [STUCK, "Stuck"], ...Object.entries(STATUS_TITLES)];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminOrdersPage() {
  const panel = useOutlet(); // one order, see AdminOrderPage.jsx
  const navigate = useNavigate();
  const { params, text, status, page, size, change, clear } = useListAddress();
  const isStuck = params.has("stuck");
  // The orders of one delivery time, from the link on the page "Delivery times"
  const delivery = params.get("window") && params.get("day") ? { windowId: params.get("window"), day: params.get("day") } : null;
  const { data, error, isPlaceholderData } = useOrders({ text, status, isStuck, delivery, page, size });

  const tabs = useWaitingTabs(TABS, (tab) => `/admin/orders?${tab === STUCK ? "stuck=true" : `status=${tab}`}`);

  function chooseTab(tab) {
    // The stuck orders have no search: there should be only a few
    change(tab === STUCK ? { ...NO_DELIVERY, stuck: "true", status: "", q: "" } : { ...NO_DELIVERY, stuck: "", status: tab });
  }

  /** "KD-12" and Enter opens the order. */
  function openOrder(typed) {
    const orderNumber = typed.match(/^kd-?(\d+)$/i);
    if (orderNumber) navigate(`/admin/orders/${orderNumber[1]}`);
    return Boolean(orderNumber);
  }

  return (
    <div className="list-page">
      {panel ?? <title>Orders | Kadai admin</title>}
      <div className="ai-head">
        <h1>Orders</h1>
        <ListSearch name="Orders" placeholder="Order number, customer, mobile, city, product or tracking number"
          text={text} onEnter={openOrder} onSearch={(q) => change({ ...NO_DELIVERY, q, stuck: "" }, { replace: true })} />
      </div>
      {delivery && (
        <p className="delivery-filter">
          <Icon name="truck" /> <strong>To bring on {formatDay(delivery.day)}</strong> {params.get("time")}
          <button className="link-button" onClick={clear}>
            Show all orders
          </button>
        </p>
      )}
      <section className="card list-box">
        <div className="list-tools only-tabs">
          <ListTabs tabs={tabs} chosen={delivery ? null : isStuck ? STUCK : status} onChoose={chooseTab} />
        </div>
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {data && !isPlaceholderData && `${data.total}${data.hasMore ? " or more" : ""} orders found`}
        </p>
        {data?.orders.length > 0 && <OrderRows key={params.toString()} orders={data.orders} isOld={isPlaceholderData} />}
        {data?.orders.length === 0 && !isPlaceholderData && (
          <div className="list-message">
            <p>{text ? `We found no orders for "${text}".` : "There are no orders here."}</p>
            {(text || status || isStuck || delivery || params.has("page")) && (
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
            // The link covers the row, so only a title on the row can show the texts that are cut
            <tr key={order.id} title={`${order.address.fullName}, ${order.address.city}\n${listProducts(order.items)}`}>
              <td>
                <PanelLink to={`/admin/orders/${order.id}`}>{order.orderNumber}</PanelLink>
              </td>
              <td>
                {order.address.fullName}
                <p className="quiet">{order.address.city}</p>
              </td>
              <td>
                <p className="products">{listProducts(order.items)}</p>
                <p className="quiet">{countPieces(order.items)}</p>
              </td>
              <td>
                {formatDateTime(order.placedAt)}
                {order.deliveryTime && isOnItsWay(order.status) && (
                  <p className="quiet delivery-line">For {order.deliveryTime}</p>
                )}
              </td>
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

function listProducts(items) {
  return items.map((item) => item.name).join(", ");
}

function countPieces(items) {
  const pieces = items.reduce((sum, item) => sum + item.quantity, 0);
  return pieces === 1 ? "1 piece" : `${pieces} pieces`;
}
