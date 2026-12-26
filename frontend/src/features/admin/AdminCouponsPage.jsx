import { useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDate, formatNumber, formatPrice } from "../../shared/formatters.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { today } from "./dashboard/period.js";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { NewCoupon } from "./NewCoupon.jsx";
import { SidePanel } from "./SidePanel.jsx";

/** On a big screen the page is as high as the window, and only the rows of the table scroll. */
export function AdminCouponsPage() {
  const address = useListAddress();
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/coupons",
    new URLSearchParams({ q: address.text, page: address.page, size: address.size }));
  const [isCreating, setIsCreating] = useState(false);
  const [created, setCreated] = useState("");
  const customerId = address.params.get("for"); // from the page of a customer: a coupon only for this customer

  function openForm() {
    setCreated("");
    setIsCreating(true);
  }

  function closeForm() {
    setIsCreating(false);
    if (customerId) address.change({ for: "" }, { replace: true });
  }

  return (
    <div className="list-page">
      <title>Coupons | Kadai admin</title>
      <div className="ai-head">
        <div>
          <h1>Coupons</h1>
          {!created && <p className="quiet ai-note">Once for each customer. A cancelled order does not count.</p>}
          <p className="ai-note saved-note" role="status">{created && `The coupon ${created} is ready.`}</p>
        </div>
        <ListSearch name="Coupons" placeholder="Coupon code" text={address.text}
          onSearch={(q) => address.change({ q }, { replace: true })} />
        <button className="button" onClick={openForm}>
          New coupon
        </button>
      </div>
      <ListBox name="Coupons" total={data?.total} isOld={isPlaceholderData} error={error} address={address} list={data}
        emptyText="There are no coupons yet.">
        {/* tabIndex: the keyboard can scroll the list */}
        <div key={address.params.toString()} className="table-box row-list coupon-list" tabIndex={0} role="group"
          aria-label="Coupons" aria-busy={isPlaceholderData}>
          <table>
            <thead>
              <tr>
                <th>Code</th>
                <th className="number">Discount</th>
                <th className="number">Minimum order</th>
                <th>Used</th>
                <th>Last day</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {data?.coupons.map((coupon) => (
                <CouponRow key={coupon.id} coupon={coupon} />
              ))}
            </tbody>
          </table>
        </div>
      </ListBox>
      {(isCreating || customerId) && (
        <SidePanel label="New coupon" onClosed={closeForm}>
          {(close) => <NewCoupon customerId={customerId} close={close} onCreated={setCreated} />}
        </SidePanel>
      )}
    </div>
  );
}

function CouponRow({ coupon }) {
  const action = coupon.active ? "stop" : "start";
  const change = useAdminChange("POST", `/api/admin/coupons/${coupon.id}/${action}`);
  return (
    <>
      <tr>
        <td>
          <strong>{coupon.code}</strong>
          {coupon.category && <div className="quiet">{coupon.category}</div>}
          {coupon.customerId && (
            <div>
              <Link to={`/admin/customers/${coupon.customerId}`}>For one customer</Link>
            </div>
          )}
        </td>
        <td className="number">{coupon.percent ? `${coupon.percent}%` : formatPrice(coupon.amount)}</td>
        <td className="number">{formatPrice(coupon.minimumTotal)}</td>
        <td>
          {formatNumber(coupon.uses)} of {formatNumber(coupon.maxUses)}
          <progress max={coupon.maxUses} value={coupon.uses} aria-label={`Used ${coupon.code}`} />
        </td>
        <td>{formatDate(coupon.lastDay)}</td>
        <td>
          <Badge tone={statusText(coupon) === "Active" ? "success" : undefined}>{statusText(coupon)}</Badge>
        </td>
        <td>
          <button className="link-button" aria-label={`${action} ${coupon.code}`} disabled={change.isPending}
            onClick={() => change.mutate({ version: coupon.version })}>
            {coupon.active ? "Stop" : "Start again"}
          </button>
        </td>
      </tr>
      {change.error && (
        <tr className="error-row">
          <td colSpan={7}>
            <ErrorMessage error={change.error} />
          </td>
        </tr>
      )}
    </>
  );
}

function statusText(coupon) {
  if (!coupon.active) {
    return "Stopped";
  }
  if (coupon.lastDay < today()) {
    return "Ended";
  }
  if (coupon.firstDay > today()) { // also false if there is no first day
    return `Starts on ${formatDate(coupon.firstDay)}`;
  }
  return coupon.uses >= coupon.maxUses ? "Used up" : "Active";
}
