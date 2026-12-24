import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDate, formatNumber, formatPrice } from "../../shared/formatters.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { today } from "./dashboard/period.js";
import { PageButtons } from "./PageButtons.jsx";

export function AdminCouponsPage() {
  const [params] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/coupons", params);

  return (
    <>
      <title>Coupons | Kadai admin</title>
      <h1>Coupons</h1>
      <p className="quiet">Each customer can use a coupon once. After a cancelled order it can be used again.</p>
      <ErrorMessage error={error} />
      {data?.total === 0 && <p>There are no coupons yet.</p>}
      {data?.coupons.length > 0 && (
        <div className="table-box">
          <table>
            <thead>
              <tr>
                <th>Code</th>
                <th className="number">Discount</th>
                <th className="number">Minimum order</th>
                <th className="number">Used</th>
                <th>Last day</th>
                <th>Status</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {data.coupons.map((coupon) => (
                <CouponRow key={coupon.id} coupon={coupon} />
              ))}
            </tbody>
          </table>
        </div>
      )}
      {/* The form waits for the list. Otherwise a list that is still loading could miss the new coupon. */}
      {data && (
        <>
          <PageButtons list={data} />
          <NewCoupon />
        </>
      )}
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
      <td className="number">{coupon.percent}%</td>
      <td className="number">{formatPrice(coupon.minimumTotal)}</td>
      <td className="number">
        {formatNumber(coupon.uses)} of {formatNumber(coupon.maxUses)}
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
  return coupon.uses >= coupon.maxUses ? "Used up" : "Active";
}

function NewCoupon() {
  const create = useAdminChange("POST", "/api/admin/coupons");
  const fieldErrors = create.error?.fieldErrors ?? {};

  function submit(event) {
    event.preventDefault();
    const formElement = event.target;
    const form = new FormData(formElement);
    create.mutate(
      {
        code: form.get("code"),
        percent: Number(form.get("percent")),
        minimumTotal: Number(form.get("minimumTotal")),
        maxUses: Number(form.get("maxUses")),
        lastDay: form.get("lastDay"),
      },
      { onSuccess: () => formElement.reset() },
    );
  }

  return (
    <section>
      <h2>New coupon</h2>
      <form className="admin-form" onSubmit={submit}>
        <Field label="Code, 4 to 20 letters and numbers" name="code" pattern="[A-Za-z0-9]{4,20}" maxLength={20}
          autoComplete="off" error={fieldErrors.code} />
        <Field label="Discount in percent" name="percent" type="number" min={1} max={90} error={fieldErrors.percent} />
        <Field label="Minimum order in rupees" name="minimumTotal" type="number" min={0} max={10000000} step={0.01}
          defaultValue={0} error={fieldErrors.minimumTotal} />
        <Field label="How many orders can use it?" name="maxUses" type="number" min={1} max={1000000}
          error={fieldErrors.maxUses} />
        <Field label="Last day" name="lastDay" type="date" min={today()} error={fieldErrors.lastDay} />
        <p className="quiet">You cannot change a coupon later. But you can stop it, and create a new one.</p>
        <ErrorMessage error={create.error} />
        {create.isSuccess && <p role="status">The coupon {create.data.code} is ready.</p>}
        <button className="button" disabled={create.isPending}>
          Create coupon
        </button>
      </form>
    </section>
  );
}
