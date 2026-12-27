import { Link } from "react-router";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { AddButton } from "../catalogue/ProductCard.jsx";

/**
 * Up to 4 products side by side. The shop writes the values, not the AI.
 * @param {object[]} products one column each
 * @param {{title: string, values: string[]}[]} rows the values are in the order of the products
 */
export function ComparisonTable({ products, rows, stock }) {
  return (
    // tabIndex: with four products on a phone the table is wider than the window, so the arrow keys must move it
    <div className="comparison" role="region" aria-label="Comparison" tabIndex={0}>
      <table>
        <thead>
          <tr>
            <th scope="col">Product</th>
            {products.map(({ id, name, category, photoId }) => (
              <th key={id} scope="col">
                <Link to={`/products/${id}`}>
                  <ProductPicture name={name} category={category} photoId={photoId} />
                  {name}
                </Link>
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {rows.map(({ title, values }) => (
            <tr key={title} className={title.startsWith("Price") ? "comparison-price" : undefined}>
              <th scope="row">{title}</th>
              {values.map((value, index) => (
                <td key={products[index].id}>{value}</td>
              ))}
            </tr>
          ))}
        </tbody>
        <tfoot>
          <tr>
            <td />
            {products.map((product) => (
              <td key={product.id}>
                <AddButton product={product} stock={stock} />
              </td>
            ))}
          </tr>
        </tfoot>
      </table>
    </div>
  );
}
