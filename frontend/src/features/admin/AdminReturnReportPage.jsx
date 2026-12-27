import { Link, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatNumber, formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { SectionTitle } from "../../shop/SectionTitle.jsx";
import { useReturnReport } from "./adminHooks.js";
import { readPeriod, today } from "./dashboard/period.js";
import { PeriodPicker } from "./dashboard/PeriodPicker.jsx";
import { formatDays } from "./dashboard/texts.js";

/** Which products come back, and how much money goes back to the customers. */
export function AdminReturnReportPage() {
  const [params] = useSearchParams();
  const period = readPeriod(params, today());
  const { data: report, error, isPlaceholderData } = useReturnReport(period);

  return (
    <div className="report-page">
      <title>Report of the returns | Kadai admin</title>
      <div className="ai-head dash-head">
        <div>
          <h1>Report of the returns</h1>
          <p className="quiet ai-note">
            {formatDays(period.from, period.to)}. <Link to="/admin/returns">All returns</Link>
          </p>
        </div>
        <PeriodPicker period={period} />
      </div>
      <ErrorMessage error={error} />
      {!report && !error && <Loading />}
      {report && (
        <div className="report" aria-busy={isPlaceholderData}>
          <section className="card report-sales">
            <SectionTitle title="Most returned products" />
            <ProductTable products={report.products} />
          </section>
          <section className="card">
            <SectionTitle title="All returns" />
            <Totals report={report} />
          </section>
        </div>
      )}
    </div>
  );
}

function ProductTable({ products }) {
  if (products.length === 0) {
    return <p className="quiet">No return was refunded in this time.</p>;
  }
  return (
    <div className="scroll-table" tabIndex={0} role="group" aria-label="Most returned products">
      <table className="best-sellers">
        <thead>
          <tr>
            <th>Product</th>
            <th className="number">Pieces</th>
            <th className="number">Damaged</th>
            <th className="number">Refunded</th>
          </tr>
        </thead>
        <tbody>
          {products.map(({ productId, name, pieces, damagedPieces, refundedMoney }) => (
            <tr key={productId}>
              <td>
                <div className="product-cell">
                  <ProductPicture name={name} />
                  <Link to={`/admin/products/${productId}`}>{name}</Link>
                </div>
              </td>
              <td className="number">{formatNumber(pieces)}</td>
              <td className="number">{formatNumber(damagedPieces)}</td>
              <td className="number">{formatPrice(refundedMoney)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function Totals({ report }) {
  const lines = [
    ["New returns", formatNumber(report.requested)],
    ["Refused", formatNumber(report.refused)],
    ["Refunded", formatNumber(report.refunded)],
    ["Refunded pieces", formatNumber(report.pieces)],
    ["Damaged pieces", formatNumber(report.damagedPieces)],
    ["Refunded money", formatPrice(report.refundedMoney)],
  ];

  return (
    <>
      <dl className="return-totals">
        {lines.map(([title, value]) => (
          <div key={title}>
            <dt>{title}</dt>
            <dd>{value}</dd>
          </div>
        ))}
      </dl>
      <p className="quiet">
        A return counts on the day when the money went back, or when we refused it. So a new return of today can be a
        refund of next week.
      </p>
    </>
  );
}
