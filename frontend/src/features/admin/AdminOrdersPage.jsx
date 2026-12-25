import { useEffect, useRef, useState } from "react";
import { Link, useNavigate, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { Icon } from "../../shop/Icon.jsx";
import { StatusBadge } from "../orders/StatusBadge.jsx";
import { STATUS_TITLES } from "../orders/statusTexts.js";
import { useOrders } from "./adminHooks.js";
import { PageNumbers } from "./PageNumbers.jsx";

const STUCK = "STUCK"; // not a status: the order waits too long for another service
const TABS = [["", "All"], [STUCK, "Stuck"], ...Object.entries(STATUS_TITLES)];

/** The search, the tab and the page are in the address, so the back button works. */
export function AdminOrdersPage() {
  const [params, setParams] = useSearchParams();
  const isStuck = params.has("stuck");
  const status = params.get("status") ?? "";
  const text = params.get("q") ?? "";
  const size = Number(params.get("size") ?? 20);
  const { data, error, isPlaceholderData } = useOrders({
    text, status, isStuck, size, page: Number(params.get("page") ?? 0),
  });

  /** Changes a part of the address. An empty value removes it. Without a new page number, the list starts again. */
  function change(changes, options) {
    setParams((old) => {
      const next = new URLSearchParams(old);
      next.delete("page");
      for (const [name, value] of Object.entries(changes)) {
        if (value) next.set(name, value);
        else next.delete(name);
      }
      return next;
    }, options);
  }

  function chooseTab(tab) {
    // The stuck orders have no search: there should be only a few
    change(tab === STUCK ? { stuck: "true", status: "", q: "" } : { stuck: "", status: tab });
  }

  return (
    <>
      <title>Orders | Kadai admin</title>
      <h1>Orders</h1>
      <section className="card list-box">
        <div className="list-tools">
          <OrderSearch text={text} onSearch={(q) => change({ q, stuck: "" }, { replace: true })} />
          <div className="list-tabs" role="group" aria-label="Status">
            {TABS.map(([tab, title]) => (
              <button key={tab} aria-pressed={tab === (isStuck ? STUCK : status)} onClick={() => chooseTab(tab)}>
                {title}
              </button>
            ))}
          </div>
        </div>
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {data && !isPlaceholderData && `${data.total}${data.hasMore ? " or more" : ""} orders found`}
        </p>
        {data?.orders.length > 0 && <OrderRows orders={data.orders} isOld={isPlaceholderData} />}
        {data?.orders.length === 0 && !isPlaceholderData && (
          <div className="list-message">
            <p>{text ? `We found no orders for "${text}".` : "There are no orders here."}</p>
            {(text || status || isStuck || params.has("page")) && (
              <button className="button button-white" onClick={() => setParams({})}>
                Show all orders
              </button>
            )}
          </div>
        )}
        {data?.orders.length > 0 && (
          <PageNumbers list={data} onPage={(page) => change({ page })} onSize={(rows) => change({ size: rows })} />
        )}
      </section>
      {data?.hasMore && <p className="quiet">The search shows the newest {data.total} orders. Write one more word to find older ones.</p>}
    </>
  );
}

/** Searches while the admin types. We wait for a short pause, so there is not one call for every letter. */
function OrderSearch({ text, onSearch }) {
  const navigate = useNavigate();
  const timer = useRef(null);
  const [typed, setTyped] = useState(text);
  const [lastText, setLastText] = useState(text);

  // The address changed, for example with the back button. While somebody types, both are the same.
  if (text !== lastText) {
    setLastText(text);
    if (text !== typed.trim()) setTyped(text);
  }
  useEffect(() => () => clearTimeout(timer.current), []);

  function type(event) {
    const value = event.target.value;
    setTyped(value);
    clearTimeout(timer.current);
    timer.current = setTimeout(() => onSearch(value.trim()), 250);
  }

  /** Enter: "KD-12" opens the order. Every other text is searched now, without waiting. */
  function submit(event) {
    event.preventDefault();
    clearTimeout(timer.current);
    const orderNumber = typed.trim().match(/^kd-?(\d+)$/i);
    if (orderNumber) {
      navigate(`/admin/orders/${orderNumber[1]}`);
    } else {
      onSearch(typed.trim());
    }
  }

  return (
    <form className="list-search" role="search" aria-label="Orders" onSubmit={submit}>
      <Icon name="search" />
      <input type="search" value={typed} onChange={type} maxLength={100} autoComplete="off"
        aria-label="Search orders" placeholder="Order number, customer, mobile, city, product or tracking number" />
    </form>
  );
}

function OrderRows({ orders, isOld }) {
  return (
    <div className="table-box order-list" aria-busy={isOld}>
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
              <td>
                {order.address.fullName}
                <p className="quiet">{order.address.city}</p>
              </td>
              <td>
                <p className="products">{order.items.map((item) => item.name).join(", ")}</p>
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
