import { useState } from "react";
import { formatNumber } from "../../../shared/formatters.js";
import { groupDays, share } from "./reportMath.js";
import { RevenueChart } from "./RevenueChart.jsx";
import { StepPicker } from "./StepPicker.jsx";

export function SalesCard({ report }) {
  const [step, setStep] = useState("DAY");
  const { purchases, customers, newCustomers } = report.totals;

  return (
    <section className="card sales-card">
      <div className="ai-card-head">
        <h2>Sales revenue</h2>
        <dl className="number-row">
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
        <StepPicker step={step} onChange={setStep} />
      </div>
      <RevenueChart groups={groupDays(report.days, step)} />
    </section>
  );
}
