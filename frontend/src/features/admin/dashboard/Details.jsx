import { useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../../shared/ErrorMessage.jsx";
import { Icon } from "../../../shop/Icon.jsx";
import { Loading } from "../../../shop/Loading.jsx";
import { useAdminList } from "../adminHooks.js";
import { ListTabs } from "../ListTabs.jsx";
import { OrderTable } from "../OrderTable.jsx";
import { SellerTable } from "./BestSellers.jsx";
import { FunnelSteps } from "./Funnel.jsx";
import { SourceList } from "./SourceBars.jsx";

const TABS = [["orders", "Newest orders"], ["sellers", "Best sellers"], ["funnel", "From visit to sale"], ["sources", "Traffic sources"]];

/** Four small reports in one card. Only one is open, so the page stays short. */
export function Details({ report, reportLink }) {
  const [tab, setTab] = useState("orders");
  const title = TABS.find(([name]) => name === tab)[1];
  const link = { orders: "/admin/orders", sellers: reportLink }[tab];

  return (
    <section className="card">
      <div className="ai-card-head">
        <h2 className="visually-hidden">Details</h2>
        <div className="segments">
          <ListTabs tabs={TABS} chosen={tab} onChoose={setTab} label="Details" />
        </div>
        {link && (
          <Link className="more-link" to={link}>
            View all <Icon name="arrow" />
          </Link>
        )}
      </div>
      {/* tabIndex: the keyboard can scroll a long list */}
      <div className="details-box" key={tab} tabIndex={0} role="group" aria-label={title}>
        {tab === "orders" && <NewestOrders />}
        {tab === "sellers" && <SellerTable sellers={report.bestSellers.slice(0, 5)} />}
        {tab === "funnel" && <FunnelSteps report={report} />}
        {tab === "sources" && <SourceList sources={report.sources} />}
      </div>
    </section>
  );
}

function NewestOrders() {
  const { data, error } = useAdminList("/api/admin/orders", "size=5");
  return (
    <>
      <ErrorMessage error={error} />
      {!data && !error && <Loading shape="table" count={5} />}
      {data?.total === 0 && <p className="quiet">There are no orders yet.</p>}
      {data?.total > 0 && <OrderTable orders={data.orders} />}
    </>
  );
}
