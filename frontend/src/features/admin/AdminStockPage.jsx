import { useState } from "react";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { ChangeStock } from "./ChangeStock.jsx";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { TableHead } from "./TableHead.jsx";
import { SidePanel } from "./SidePanel.jsx";
import { StockLevel } from "./StockLevel.jsx";
import { ALL_REASONS } from "./stockTexts.js";
import { useWaitingTabs } from "./waitingTabs.js";

const TABS = [["", "All"], ["low", "Low or out of stock"], ["unsold", "No longer sold"]];

const COLUMNS = [
  { title: "Product", sort: "name", kind: "text" },
  { title: "Available", sort: "available", kind: "number", className: "number" },
  { title: "Reserved", sort: "reserved", kind: "number", className: "number" },
  { title: "Level" },
  { title: "Change" },
];

/** On a big screen the page is as high as the window. Only the table and the recent changes scroll. */
export function AdminStockPage() {
  const address = useListAddress();
  const { params, text, page, size } = address;
  // Each tab is its own word in the address, for example "?low=true"
  const tab = ["low", "unsold"].find((name) => params.get(name) === "true") ?? "";
  const filter = new URLSearchParams({ q: text, page, size, ...address.options });
  if (tab) filter.set(tab, "true");
  const { data, error, isPlaceholderData } = useAdminList("/api/admin/stock", filter);
  const [chosen, setChosen] = useState(null);
  const [saved, setSaved] = useState("");
  const tabs = useWaitingTabs(TABS, (name) => `/admin/stock?${name}=true`);

  function chooseTab(name) {
    address.change({ low: name === "low" && "true", unsold: name === "unsold" && "true" });
  }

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
          {!saved && <p className="quiet ai-note">Reserved items belong to orders that are not shipped yet. Click a product to see these orders.</p>}
          <p className="ai-note saved-note" role="status">{saved}</p>
        </div>
      </div>
      <div className="safety-layout with-side">
        <div className="safety-main">
          <ListBox name="Stock" total={data?.total} isOld={isPlaceholderData} error={error} address={address} tabs={tabs} chosen={tab}
            onChoose={chooseTab} columns={COLUMNS}
            list={data} placeholder="Name or model number" emptyText="There are no products here.">
            <StockRows address={address} stock={data?.stock} isOld={isPlaceholderData} onChoose={choose} />
          </ListBox>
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

function StockRows({ address, stock, isOld, onChoose }) {
  return (
    // tabIndex: the keyboard can scroll the list
    <div className="table-box row-list stock-list" tabIndex={0} role="group" aria-label="Stock" aria-busy={isOld}>
      <table>
        <TableHead columns={COLUMNS} address={address} />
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
                {item.sold ? <StockLevel available={item.available} /> : <Badge>No longer sold</Badge>}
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
