import { useRatings } from "../reviews/reviewHooks.js";
import { ProductCard } from "./ProductCard.jsx";

export function ProductGrid({ products, stock }) {
  const ratings = useRatings(products.map((product) => product.id));
  return (
    <ul className="product-grid">
      {products.map((product) => (
        <li key={product.id}>
          <ProductCard product={product} stock={stock} rating={ratings?.get(product.id)} />
        </li>
      ))}
    </ul>
  );
}
