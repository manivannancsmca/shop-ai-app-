import { Link } from "react-router";
import { formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { Stars } from "../reviews/Stars.jsx";
import { useRatings } from "../reviews/reviewHooks.js";
import { StockText } from "./StockText.jsx";

export function ProductGrid({ products, stock }) {
  const ratings = useRatings(products.map((product) => product.id));
  return (
    <ul className="product-grid">
      {products.map((product) => (
        <li key={product.id}>
          <Link className="product-card" to={`/products/${product.id}`}>
            <ProductPicture category={product.category} id={product.id} photoId={product.photoId} />
            <h3>{product.name}</h3>
            <p className="quiet">{Object.values(product.attributes).slice(0, 3).join(", ")}</p>
            <p className="price">{formatPrice(product.price, product.currency)}</p>
            <RatingText rating={ratings?.get(product.id)} />
            <StockText stock={stock} productId={product.id} />
          </Link>
        </li>
      ))}
    </ul>
  );
}

/** Nothing if there are no reviews, or if the ratings cannot be loaded. */
function RatingText({ rating }) {
  if (!rating) {
    return null;
  }
  return (
    <p>
      <Stars rating={rating.averageRating} /> <span className="quiet">({rating.reviewCount})</span>
    </p>
  );
}
