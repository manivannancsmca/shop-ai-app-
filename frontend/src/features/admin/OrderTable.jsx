import { Link } from "react-router";
import { formatDateTime, formatPrice } from "../../shared/formatters.js";
import { STATUS_TITLES } from "../orders/statusTexts.js";

export function OrderTable({ orders }) {
  return (
    <div className="table-box">
      <table>
        <thead>
          <tr>
            <th>Order</th>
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
                <p className="quiet">{order.address.fullName}</p>
              </td>
              <td>{formatDateTime(order.placedAt)}</td>
              <td className="number">{formatPrice(order.total, order.currency)}</td>
              <td>{STATUS_TITLES[order.status]}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
