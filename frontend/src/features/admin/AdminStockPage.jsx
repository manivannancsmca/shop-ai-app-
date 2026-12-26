import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";
import { ChangeStock } from "./ChangeStock.jsx";
import { useListAddress } from "./listHooks.js";
import { ListSearch } from "./ListSearch.jsx";
import { ListTabs } from "./ListTabs.jsx";
import { PageNumbers } from "./PageNumbers.jsx";
import { SidePanel } from "./SidePanel.jsx";
import { StockLevel } from "./StockLevel.jsx";
import { ALL_REASONS } from "./stockTexts.js";
import { useWaitingTabs } from "./waitingTabs.jsx";

const TABS = [["", "All"], ["true", "Low or out of stock"]];

/** On a big screen the page is as high as the window. Only the table and the recent changes scroll. */
export function AdminStockPage() {
  const { params, text, page, size, change, clear } = useListAddress();
  const low = params.get("low") === "true" ? "true" : "";
  const filter = new URLSearchParams({ q: text, page, size });
  if (low) filter.set("low", low);
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/stock", filter);
  const [chosen, setChosen] = useState(null);
  const [saved, setSaved] = useState("");
  const tabs = useWaitingTabs(TABS, (tab) => `/admin/stock?low=${tab}`);

  function choose(item) {
    setSaved("");
    setChosen(item);
  }

  return (
    <div className="list-page">
      <title>Stock | Kadai admin</title>
      <div className="ai-head">
        <div>
          <h1>Stock</h1>
          {!saved && <p className="quiet ai-note">Reserved items belong to orders that are not shipped yet.</p>}
          <p className="ai-note saved-note" role="status">{saved}</p>
        </div>
        <ListSearch name="Stock" placeholder="Name or model number" text={text}
          onSearch={(q) => change({ q }, { replace: true })} />
      </div>
      <div className="safety-layout with-side">
        <div className="safety-main">
          <section className="card list-box">
            <div className="list-tools only-tabs">
              <ListTabs tabs={tabs} chosen={low} onChoose={(tab) => change({ low: tab })} />
            </div>
            <ErrorMessage error={error} />
            <p className="visually-hidden" role="status">
              {data && !isPlaceholderData && `${data.total} products found`}
            </p>
            {data?.stock.length > 0 && (
              <StockRows key={params.toString()} stock={data.stock} isOld={isPlaceholderData} onChoose={choose} />
            )}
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
        </div>
        <RecentChanges />
      </div>
      {chosen && (
        <SidePanel label="Change stock" isNarrow onClosed={() => setChosen(null)}>
          {(close) => (
            // The number can change while the panel is open, so we take the newest one from the list
            <ChangeStock item={data?.stock.find((item) => item.productId === chosen.productId) ?? chosen} close={close}
              onSaved={(number) => setSaved(`Saved: ${chosen.name}, ${number > 0 ? "+" : ""}${number}.`)} />
          )}
        </SidePanel>
      )}
    </div>
  );
}

function StockRows({ stock, isOld, onChoose }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list stock-list" tabIndex={0} role="group" aria-label="Stock" aria-busy={isOld}>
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
            // The button covers the row, so only a title on the row can show a name that is cut
            <tr key={item.productId} title={`${item.name}\n${item.sku}`}>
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

function RecentChanges() {
  const { data, error } = useAdminList("/api/admin/stock/movements");
  return (
    // tabIndex: the keyboard can scroll the changes
    <section className="safety-side card stock-changes" tabIndex={0} aria-label="Recent changes">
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
