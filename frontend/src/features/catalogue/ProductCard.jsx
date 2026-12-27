import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { Button } from "../../shop/Button.jsx";
import { useAddToCart } from "../cart/cartHooks.js";
import { Stars } from "../reviews/Stars.jsx";
import { StockText } from "./StockText.jsx";

export function ProductCard({ product, stock, rating }) {
  return (
    <article className="product-card">
      <Link to={`/products/${product.id}`}>
        <ProductPicture name={product.name} category={product.category} photoId={product.photoId} />
        <div className="product-card-text">
          <h3>{product.name}</h3>
          <p className="quiet">{getPackSize(product)}</p>
          <p className="price">{formatPrice(product.price, product.currency)}</p>
          <RatingText rating={rating} />
          <StockText stock={stock} productId={product.id} />
        </div>
      </Link>
      <AddButton product={product} stock={stock} />
    </article>
  );
}

/** For example "1 kg". A product without a "Pack" shows its first details instead. */
function getPackSize({ attributes }) {
  return attributes.Pack ?? Object.values(attributes).slice(0, 3).join(", ");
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

/** Adds one piece. It is next to the link and not inside, because a link must not contain a button. */
export function AddButton({ product, stock }) {
  const { add, canAdd, inCart, error } = useAddToCart(product.id);
  const isOutOfStock = stock && !stock.get(product.id);
  return (
    <div className="product-card-action">
      <Button size="small" icon="cart" disabled={!canAdd || isOutOfStock} onClick={() => add(1)}>
        <span>
          Add<span className="visually-hidden"> {product.name} to cart</span>
          {inCart > 0 && ` (${inCart})`}
        </span>
      </Button>
      <p className="visually-hidden" role="status">
        {inCart > 0 && `${inCart} in your cart`}
      </p>
      <ErrorMessage error={error} />
    </div>
  );
}
