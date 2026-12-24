import { useState } from "react";
import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { PageButtons } from "./PageButtons.jsx";
import { ProductStock } from "./ProductStock.jsx";

const REASONS = { NEW_DELIVERY: "New delivery", COUNT_CORRECTION: "Count correction", DAMAGED: "Damaged" };

/** The server sets this reason, so it is not in the form. */
const ALL_REASONS = { ...REASONS, CUSTOMER_RETURN: "Customer return" };

export function AdminStockPage() {
  const [params, setParams] = useSearchParams();
  const { data, error } = useAdminList("/api/admin/stock", params);
  const [chosenId, setChosenId] = useState(null);
  const chosen = data?.stock.find((item) => item.productId === chosenId);
  const isLowOnly = params.get("low") === "true";

  return (
    <>
      <title>Stock | Kadai admin</title>
      <h1>Stock</h1>
      <p className="quiet">Reserved items belong to orders that are not shipped yet.</p>
      <label className="checkbox">
        <input type="checkbox" checked={isLowOnly} onChange={() => setParams(isLowOnly ? {} : { low: "true" })} />
        Only low or out of stock
      </label>
      <ErrorMessage error={error} />
      <div className="checkout-layout">
        <section>
          {data?.total === 0 && <p>There are no products here.</p>}
          {data?.stock.length > 0 && <StockTable stock={data.stock} onChoose={setChosenId} />}
          {data && <PageButtons list={data} />}
        </section>
        <aside>
          {/* "key" starts with an empty form when the admin chooses another product */}
          {chosen ? <ChangeForm key={chosenId} item={chosen} /> : <p className="summary">Choose a product to change its stock.</p>}
          <RecentChanges />
        </aside>
      </div>
    </>
  );
}

function StockTable({ stock, onChoose }) {
  return (
    <div className="table-box">
      <table>
        <thead>
          <tr>
            <th>Product</th>
            <th className="number">Available</th>
            <th className="number">Reserved</th>
            <th>Change</th>
          </tr>
        </thead>
        <tbody>
          {stock.map((item) => (
            <tr key={item.productId}>
              <td>
                <strong>{item.name}</strong>
                <p className="quiet">{item.sku}</p>
              </td>
              <ProductStock item={item} />
              <td>
                <button className="link-button" aria-label={`Change ${item.name}`} onClick={() => onChoose(item.productId)}>
                  Change
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function ChangeForm({ item }) {
  const [number, setNumber] = useState(""); // a text, because the admin can be in the middle of typing "-2"
  const save = useAdminChange("POST", `/api/admin/stock/${item.productId}/adjustments`, () => setNumber(""));
  const change = Number(number);
  const after = item.available + change;

  function submit(event) {
    event.preventDefault();
    save.mutate({ change, reason: new FormData(event.target).get("reason") });
  }

  return (
    <form className="summary" onSubmit={submit}>
      <h2>{item.name}</h2>
      <Field label="Add items, or remove with a minus" type="number" step="1" min={-item.available} max="100000"
        placeholder="10 or -2" value={number} onChange={(event) => setNumber(event.target.value)} autoFocus />
      <Field as="select" label="Reason" name="reason">
        {Object.entries(REASONS).map(([reason, title]) => (
          <option key={reason} value={reason}>
            {title}
          </option>
        ))}
      </Field>
      <p>
        Available after this change: <strong>{after}</strong>
      </p>
      <ErrorMessage error={save.error} />
      {save.isSuccess && number === "" && <p role="status">Saved.</p>}
      <button className="button" disabled={save.isPending || change === 0}>
        Save change
      </button>
    </form>
  );
}

function RecentChanges() {
  const { data, error } = useAdminList("/api/admin/stock/movements");
  return (
    <section>
      <h2>Recent changes</h2>
      <ErrorMessage error={error} />
      {data?.length === 0 && <p>There are no changes yet.</p>}
      <ul className="message-list">
        {data?.map((movement, index) => (
          <li key={index} className="summary-line">
            <span>
              {movement.name}
              <br />
              <span className="quiet">
                {ALL_REASONS[movement.reason]}, {formatDateTime(movement.createdAt)}
              </span>
            </span>
            <strong>{movement.change > 0 ? `+${movement.change}` : movement.change}</strong>
          </li>
        ))}
      </ul>
    </section>
  );
}
