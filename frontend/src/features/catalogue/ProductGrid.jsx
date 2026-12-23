import { Link } from "react-router";
import { formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { StockText } from "./StockText.jsx";

export function ProductGrid({ products, stock }) {
  return (
    <ul className="product-grid">
      {products.map((product) => (
        <li key={product.id}>
          <Link className="product-card" to={`/products/${product.id}`}>
            <ProductPicture category={product.category} id={product.id} />
            <h3>{product.name}</h3>
            <p className="quiet">{Object.values(product.attributes).slice(0, 3).join(", ")}</p>
            <p className="price">{formatPrice(product.price, product.currency)}</p>
            <StockText stock={stock} productId={product.id} />
          </Link>
        </li>
      ))}
    </ul>
  );
}
