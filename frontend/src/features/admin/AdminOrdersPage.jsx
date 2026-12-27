import { useState } from "react";
import { useNavigate, useOutlet } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { StatusBadge } from "../orders/StatusBadge.jsx";
import { isOnItsWay, STATUS_TITLES } from "../orders/statusTexts.js";
import { useOrders } from "./adminHooks.js";
import { today } from "./dashboard/period.js";
import { formatDay, formatDays } from "./dashboard/texts.js";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { chooseChartDays } from "./orderCharts.js";
import { OrderCharts } from "./OrderCharts.jsx";
import { TableHead } from "./TableHead.jsx";
import { PanelLink } from "./RoutePanel.jsx";
import { useLiveOrders } from "./useLiveOrders.js";
import { useWaitingTabs } from "./waitingTabs.js";

const STUCK = "STUCK"; // not a status: the order waits too long for another service
const NO_DELIVERY = { window: "", day: "", time: "" };
const CHARTS_NOTE = "kadai-admin-order-charts"; // "open" or "closed", so the next visit looks the same
const TABS = [["", "All"], [STUCK, "Stuck"], ...Object.entries(STATUS_TITLES)];

const COLUMNS = [
  { title: "Order", sort: "id", kind: "number" },
  { title: "Customer", sort: "address.fullName", kind: "text" },
  { title: "Products" },
  { title: "Placed", sort: "placedAt", kind: "date" },
  { title: "Total", sort: "total", kind: "number", className: "number" },
  { title: "Status", sort: "status", kind: "group" },
];

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminOrdersPage() {
  const panel = useOutlet(); // one order, see AdminOrderPage.jsx
  const navigate = useNavigate();
  const address = useListAddress();
  const { params, text, status, page, size, change } = address;
  const isStuck = params.has("stuck");
  // The orders of one delivery time, from the link on the page "Delivery times"
  const delivery = params.get("window") && params.get("day") ? { windowId: params.get("window"), day: params.get("day") } : null;
  // Both are their own short list, without days and order
  const isOwnList = isStuck || delivery !== null;
  const options = isOwnList ? {} : address.options;
  const columns = isOwnList ? COLUMNS.map(({ title, className }) => ({ title, className })) : COLUMNS;
  const [hasCharts, setHasCharts] = useState(readChartsNote);
  const chartDays = isOwnList ? null : chooseChartDays(options.from, options.to, today());
  const showsCharts = hasCharts && chartDays !== null;
  const changedIds = useLiveOrders();
  const { data, error, isPlaceholderData } = useOrders({ text, status, isStuck, delivery, page, size, options });

  const tabs = useWaitingTabs(TABS, (tab) => `/admin/orders?${tab === STUCK ? "stuck=true" : `status=${tab}`}`);

  function chooseTab(tab) {
    // The stuck orders have no search: there should be only a few
    change(tab === STUCK
      ? { ...NO_DELIVERY, stuck: "true", status: "", q: "", from: "", to: "", minPrice: "", maxPrice: "", sort: "", desc: "" }
      : { ...NO_DELIVERY, stuck: "", status: tab });
  }

  function switchCharts() {
    localStorage.setItem(CHARTS_NOTE, hasCharts ? "closed" : "open");
    setHasCharts(!hasCharts);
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
        {showsCharts && (
          <p className="quiet ai-note">
            Charts: all orders, {formatDays(chartDays.from, chartDays.to)}, compared with the same number of days before
          </p>
        )}
        {chartDays && (
          <Button type="button" variant="white" size="small" icon="chart" aria-expanded={hasCharts} onClick={switchCharts}>
            {hasCharts ? "Hide charts" : "Show charts"}
          </Button>
        )}
      </div>
      {showsCharts && (
        // The list gets the days of the charts too, so it shows as many orders as the bar
        <OrderCharts days={chartDays} status={status} text={text}
          onStatus={(chosen) => change({ status: chosen, ...chartDays })} onProduct={(name) => change({ q: name, ...chartDays })} />
      )}
      {delivery && (
        <p className="delivery-filter">
          <Icon name="truck" /> <strong>To bring on {formatDay(delivery.day)}</strong> {params.get("time")}
          <button className="link-button" onClick={address.clear}>
            Show all orders
          </button>
        </p>
      )}
      <ListBox name="Orders" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={tabs}
        chosen={isStuck ? STUCK : status} onChoose={chooseTab} onEnter={openOrder}
        onSearch={(q) => change({ ...NO_DELIVERY, q, stuck: "" }, { replace: true })} list={data}
        placeholder="Order number, customer, mobile, city, product or tracking number"
        days={isOwnList ? undefined : "Placed"} columns={columns}
        emptyText="There are no orders here.">
        <OrderRows address={address} columns={columns} orders={data?.orders} changedIds={changedIds} isOld={isPlaceholderData} />
      </ListBox>
    </div>
  );
}

/** On a phone the charts are closed at first, because the list would be far below them. */
function readChartsNote() {
  const note = localStorage.getItem(CHARTS_NOTE);
  return note ? note === "open" : window.matchMedia("(width > 48rem)").matches;
}

function OrderRows({ address, columns, orders, changedIds, isOld }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list order-list" tabIndex={0} role="group" aria-label="Orders" aria-busy={isOld}>
      <table>
        <TableHead columns={columns} address={address} />
        <tbody>
          {orders.map((order) => (
            // The link covers the row, so only a title on the row can show the texts that are cut
            <tr key={order.id} className={changedIds.includes(order.id) ? "just-changed" : undefined}
              title={`${order.address.fullName}, ${order.address.city}\n${listProducts(order.items)}`}>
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
