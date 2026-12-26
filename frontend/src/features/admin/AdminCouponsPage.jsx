import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDate, formatNumber, formatPrice } from "../../shared/formatters.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { today } from "./dashboard/period.js";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { Window } from "./Window.jsx";

export function AdminCouponsPage() {
  const address = useListAddress();
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/coupons",
    new URLSearchParams({ q: address.text, page: address.page, size: address.size }));
  const [isCreating, setIsCreating] = useState(false);
  const [created, setCreated] = useState("");

  return (
    <>
      <title>Coupons | Kadai admin</title>
      <div className="section-title">
        <h1>Coupons</h1>
        <button className="button" onClick={() => setIsCreating(true)}>
          New coupon
        </button>
      </div>
      <p className="quiet">Each customer can use a coupon once. After a cancelled order it can be used again.</p>
      <p role="status">{created && `The coupon ${created} is ready.`}</p>
      <ListBox name="Coupons" total={data?.total} isOld={isPlaceholderData} error={error} address={address} list={data}
        placeholder="Coupon code" emptyText="There are no coupons yet.">
        <div className="table-box row-list coupon-list" aria-busy={isPlaceholderData}>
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
      {isCreating && <NewCoupon onClose={() => setIsCreating(false)} onCreated={setCreated} />}
    </>
  );
}

function CouponRow({ coupon }) {
  const action = coupon.active ? "stop" : "start";
  const change = useAdminChange("POST", `/api/admin/coupons/${coupon.id}/${action}`);
  return (
    <tr>
      <td>
        <strong>{coupon.code}</strong>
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
        <ErrorMessage error={change.error} />
      </td>
    </tr>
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

function NewCoupon({ onClose, onCreated }) {
  const create = useAdminChange("POST", "/api/admin/coupons");
  const fieldErrors = create.error?.fieldErrors ?? {};
  const [kind, setKind] = useState("percent");

  function submit(event, close) {
    event.preventDefault();
    const form = new FormData(event.target);
    create.mutate(
      {
        code: form.get("code"),
        [kind]: Number(form.get(kind)), // the server accepts only one of the two
        minimumTotal: Number(form.get("minimumTotal")),
        maxUses: Number(form.get("maxUses")),
        firstDay: form.get("firstDay"),
        lastDay: form.get("lastDay"),
      },
      {
        onSuccess: (coupon) => {
          onCreated(coupon.code);
          close();
        },
      },
    );
  }

  return (
    <Window title="New coupon" onClose={onClose}>
      {(close) => (
        <form onSubmit={(event) => submit(event, close)}>
          <Field label="Code, 4 to 20 letters and numbers" name="code" pattern="[A-Za-z0-9]{4,20}" maxLength={20}
            autoComplete="off" error={fieldErrors.code} autoFocus />
          <Field label="Kind of discount" as="select" value={kind} onChange={(event) => setKind(event.target.value)}>
            <option value="percent">Percentage</option>
            <option value="amount">Fixed amount</option>
          </Field>
          {kind === "percent" ? (
            <Field key="percent" label="Discount in percent" name="percent" type="number" min={1} max={90}
              error={fieldErrors.percent} />
          ) : (
            <Field key="amount" label="Discount in rupees, less than the minimum order" name="amount" type="number" min={1}
              max={1000000} step={0.01} error={fieldErrors.amount} />
          )}
          <Field label="Minimum order in rupees" name="minimumTotal" type="number" min={0} max={10000000} step={0.01}
            defaultValue={0} error={fieldErrors.minimumTotal} />
          <Field label="How many orders can use it?" name="maxUses" type="number" min={1} max={1000000}
            error={fieldErrors.maxUses} />
          <Field label="First day" name="firstDay" type="date" min={today()} defaultValue={today()}
            error={fieldErrors.firstDay} />
          <Field label="Last day" name="lastDay" type="date" min={today()} error={fieldErrors.lastDay} />
          <p className="quiet">You cannot change a coupon later. But you can stop it, and create a new one.</p>
          <ErrorMessage error={create.error} />
          <div className="dialog-buttons">
            <button type="button" className="button button-white" onClick={close}>
              Cancel
            </button>
            <button className="button" disabled={create.isPending}>
              Create coupon
            </button>
          </div>
        </form>
      )}
    </Window>
  );
}
