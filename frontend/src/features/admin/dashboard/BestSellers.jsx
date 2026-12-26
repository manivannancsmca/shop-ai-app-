import { Link } from "react-router";
import { formatNumber, formatPrice } from "../../../shared/formatters.js";
import { ProductPicture } from "../../../shared/ProductPicture.jsx";
import { SectionTitle } from "../../../shop/SectionTitle.jsx";

/** @param {{sellers: object[], to?: string}} props "to" is a link to the longer list */
export function BestSellers({ sellers, to }) {
  return (
    <section className="card">
      <SectionTitle title="Best sellers" to={to} linkText="View all" />
      <SellerTable sellers={sellers} withBars />
    </section>
  );
}

/** withBars: a bar shows how many were sold, compared with the best product. */
export function SellerTable({ sellers, withBars = false }) {
  if (sellers.length === 0) {
    return <p className="quiet">Nothing was sold in this time.</p>;
  }
  return (
    <div className="scroll-table" tabIndex={0} role="group" aria-label="Best sellers">
      <table className="best-sellers">
        <thead>
          <tr>
            <th>Product</th>
            <th className="number">Sold</th>
            <th className="number">Revenue</th>
          </tr>
        </thead>
        <tbody>
          {sellers.map(({ productId, name, quantity, revenue }) => (
            <tr key={productId}>
              <td>
                <div className="product-cell">
                  <ProductPicture name={name} />
                  <div>
                    <Link to={`/admin/products/${productId}`}>{name}</Link>
                    {withBars && (
                      <span className="bar-line">
                        <span style={{ width: `${(quantity / sellers[0].quantity) * 100}%` }} />
                      </span>
                    )}
                  </div>
                </div>
              </td>
              <td className="number">{formatNumber(quantity)}</td>
              <td className="number">{formatPrice(revenue)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
