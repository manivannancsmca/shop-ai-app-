import { useState } from "react";
import { formatNumber, formatPrice } from "../../../shared/formatters.js";
import { SectionTitle } from "../../../shop/SectionTitle.jsx";
import { groupDays, share } from "./reportMath.js";
import { RevenueChart } from "./RevenueChart.jsx";
import { StepPicker } from "./StepPicker.jsx";

export function SalesCard({ report }) {
  const [step, setStep] = useState("DAY");
  const { revenue, purchases, customers, newCustomers } = report.totals;

  return (
    <section className="card wide">
      <SectionTitle title="Sales revenue" />
      <div className="card-tools">
        <StepPicker step={step} onChange={setStep} />
      </div>
      <RevenueChart groups={groupDays(report.days, step)} />
      <dl className="number-row">
        <div>
          <dt>Revenue</dt>
          <dd>{formatPrice(revenue)}</dd>
        </div>
        <div>
          <dt>Paid orders</dt>
          <dd>{formatNumber(purchases)}</dd>
        </div>
        <div>
          <dt>New customers</dt>
          <dd>{formatNumber(newCustomers)}</dd>
        </div>
        <div>
          <dt>Customers who came back</dt>
          <dd>{share(customers - newCustomers, customers)}%</dd>
        </div>
      </dl>
    </section>
  );
}
