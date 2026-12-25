import { useEffect, useRef, useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";

const REASONS = { NEW_DELIVERY: "New delivery", COUNT_CORRECTION: "Count correction", DAMAGED: "Damaged" };

/** The server sets this reason, so it is not in the form. */
const ALL_REASONS = { ...REASONS, CUSTOMER_RETURN: "Customer return" };

const TABS = [["", "All"], ["true", "Low or out of stock"]];

export function AdminStockPage() {
  const { params, text, page, size, change, clear } = useListAddress();
  const low = params.get("low") === "true" ? "true" : "";
  const filter = new URLSearchParams({ q: text, page, size });
  if (low) filter.set("low", low);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/stock", filter);
  const [chosen, setChosen] = useState(null);
  const [saved, setSaved] = useState("");

  function choose(item) {
    setSaved("");
    setChosen(item);
  }

  return (
    <>
      <title>Stock | Kadai admin</title>
      <h1>Stock</h1>
      <p className="quiet">Reserved items belong to orders that are not shipped yet.</p>
      <p role="status">{saved}</p>
      <section className="card list-box">
        <div className="list-tools">
          <ListSearch name="Stock" placeholder="Name or model number" text={text}
            onSearch={(q) => change({ q }, { replace: true })} />
          <ListTabs tabs={TABS} chosen={low} onChoose={(tab) => change({ low: tab })} />
        </div>
        <ErrorMessage error={error} />
        <p className="visually-hidden" role="status">
          {data && !isPlaceholderData && `${data.total} products found`}
        </p>
        {data?.stock.length > 0 && <StockRows stock={data.stock} isOld={isPlaceholderData} onChoose={choose} />}
        {data?.stock.length === 0 && !isPlaceholderData && (
          <div className="list-message">
            <p>{text ? `We found no products for "${text}".` : "There are no products here."}</p>
            {(text || low || params.has("page")) && (
              <button className="button button-white" onClick={clear}>
                Show all products
              </button>
            )}
          </div>
        )}
        {data?.stock.length > 0 && (
          <PageNumbers list={data} onPage={(number) => change({ page: number })}
            onSize={(rows) => change({ size: rows })} />
        )}
      </section>
      <RecentChanges />
      {/* The number can change while the window is open, so we take the newest one from the list */}
      {chosen && (
        <ChangeWindow item={data?.stock.find((item) => item.productId === chosen.productId) ?? chosen}
          onClose={() => setChosen(null)}
          onSaved={(number) => setSaved(`Saved: ${chosen.name}, ${number > 0 ? "+" : ""}${number}.`)} />
      )}
    </>
  );
}

function StockRows({ stock, isOld, onChoose }) {
  return (
    <div className="table-box row-list stock-list" aria-busy={isOld}>
      <table>
        <thead>
          <tr>
            <th>Product</th>
            <th className="number">Available</th>
            <th className="number">Reserved</th>
            <th>Level</th>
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
              <td className="number">{item.available}</td>
              <td className="number">{item.reserved}</td>
              <td>
                <StockLevel available={item.available} />
              </td>
              <td>
                <button className="link-button" aria-label={`Change ${item.name}`} onClick={() => onChoose(item)}>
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

function StockLevel({ available }) {
  if (available === 0) return <Badge tone="error">Out of stock</Badge>;
  // The same number as LOW_STOCK in StockService.java
  if (available < 5) return <Badge tone="warning">Low</Badge>;
  return <Badge tone="success">In stock</Badge>;
}

/** <dialog> is a part of HTML. The browser keeps the focus inside, and Escape closes it. */
function ChangeWindow({ item, onClose, onSaved }) {
  const dialog = useRef(null);
  const [number, setNumber] = useState(""); // a text, because the admin can be in the middle of typing "-2"
  const change = Number(number);
  const save = useAdminChange("POST", `/api/admin/stock/${item.productId}/adjustments`, () => {
    onSaved(change);
    dialog.current.close();
  });

  useEffect(() => {
    if (!dialog.current.open) dialog.current.showModal();
  }, []);

  function submit(event) {
    event.preventDefault();
    save.mutate({ change, reason: new FormData(event.target).get("reason") });
  }

  return (
    <dialog ref={dialog} aria-labelledby="change-title" onClose={onClose}>
      <form onSubmit={submit}>
        <h2 id="change-title">{item.name}</h2>
        <p className="quiet">
          {item.available} available, {item.reserved} reserved
        </p>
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
          Available after this change: <strong>{item.available + change}</strong>
        </p>
        <ErrorMessage error={save.error} />
        <div className="dialog-buttons">
          <button type="button" className="button button-white" onClick={() => dialog.current.close()}>
            Cancel
          </button>
          <button className="button" disabled={save.isPending || change === 0}>
            Save change
          </button>
        </div>
      </form>
    </dialog>
  );
}

function RecentChanges() {
  const { data, error } = useAdminList("/api/admin/stock/movements");
  return (
    <section className="card">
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
