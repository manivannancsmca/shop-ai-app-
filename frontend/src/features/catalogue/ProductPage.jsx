import { useEffect, useState } from "react";
import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { QuantityPicker } from "../../shared/QuantityPicker.jsx";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { useAddToCart } from "../cart/cartHooks.js";
import { useRatings } from "../reviews/reviewHooks.js";
import { Reviews } from "../reviews/Reviews.jsx";
import { Stars } from "../reviews/Stars.jsx";
import { countStep } from "../visits/visits.js";
import { WishlistButton } from "../wishlist/WishlistButton.jsx";
import { useMatches, useProduct, useStock } from "./catalogueHooks.js";
import { CATEGORY_LOOKS, categoryLink } from "./categories.js";
import { ProductGallery } from "./ProductGallery.jsx";
import { ProductGrid } from "./ProductGrid.jsx";
import { saveRecentId } from "./recentProducts.js";
import { StockText } from "./StockText.jsx";

export function ProductPage() {
  const { id } = useParams();
  const { data: product, error } = useProduct(id);

  useEffect(() => {
    if (product) {
      countStep("PRODUCT_VIEW");
      saveRecentId(product.id);
    }
  }, [product]);

  if (error) {
    return <ErrorMessage error={error} />;
  }
  if (!product) {
    return <Loading shape="product" />;
  }
  // Each category has its own colour, the same as on the page of the category
  const tone = CATEGORY_LOOKS[product.category]?.tone ?? "leaf";
  return (
    <div className={`product-page tone-${tone}`}>
      <title>{`${product.name} | Kadai`}</title>
      <Breadcrumb links={[{ to: "/", text: "Home" }, { to: categoryLink(product.category), text: product.category }]}
        current={product.name} />
      <div className="product-stage">
        <ProductGallery key={product.id} product={product} />
        <div className="product-text">
          <h1>{product.name}</h1>
          <RatingLink productId={product.id} />
          <p>{product.description}</p>
          <Facts product={product} />
        </div>
        <section className="buy-box" aria-label="Buy">
          <AddToCart key={product.id} product={product} />
          <div className="buy-notes">
            <WishlistButton key={`wishlist-${product.id}`} productId={product.id} />
            <ul>
              <li>
                <Icon name="truck" /> Free delivery on every order
              </li>
              <li>
                <Icon name="shield" /> Secure payment
              </li>
            </ul>
          </div>
        </section>
      </div>
      <div className="product-more">
        <GoesWellWith productId={product.id} />
        <Reviews key={product.id} productId={product.id} />
      </div>
    </div>
  );
}

function Facts({ product }) {
  return (
    <dl className="product-facts">
      {product.brand && (
        <Fact name="Brand">
          <Link to={`/search?brand=${encodeURIComponent(product.brand)}`}>{product.brand}</Link>
        </Fact>
      )}
      {Object.entries(product.attributes).map(([name, value]) => (
        <Fact key={name} name={name}>
          {value}
        </Fact>
      ))}
      <Fact name="Item number">{product.sku}</Fact>
    </dl>
  );
}

function Fact({ name, children }) {
  return (
    <div>
      <dt>{name}</dt>
      <dd>{children}</dd>
    </div>
  );
}

/** The stars below the name. A click goes down to the reviews. Nothing if there are no reviews. */
function RatingLink({ productId }) {
  const rating = useRatings([productId])?.get(productId);
  if (!rating) {
    return null;
  }
  return (
    <a className="rating-link" href="#reviews">
      <Stars rating={rating.averageRating} /> {rating.reviewCount === 1 ? "1 review" : `${rating.reviewCount} reviews`}
    </a>
  );
}

/** Shows nothing if there are no products, or if they cannot be loaded. The page is useful without them. */
function GoesWellWith({ productId }) {
  const { data: matches = [] } = useMatches(productId);
  const stock = useStock(matches.map((match) => match.id));
  if (matches.length === 0) {
    return null;
  }
  return (
    <section className="product-matches">
      <h2>Goes well with</h2>
      <ProductGrid products={matches} stock={stock} />
    </section>
  );
}

/** The price and the button. On phones, this is a bar at the bottom of the screen, so the customer can always buy. */
function AddToCart({ product }) {
  const [quantity, setQuantity] = useState(1);
  const stock = useStock([product.id]);
  const { add, canAdd, inCart, isFull, error } = useAddToCart(product.id);
  const isOutOfStock = stock && !stock.get(product.id);

  return (
    <div className="buy-bar">
      <div className="buy-price">
        <p>
          <strong>{formatPrice(product.price, product.currency)}</strong> <span className="quiet">Tax included</span>
        </p>
        <StockText stock={stock} productId={product.id} />
      </div>
      <QuantityPicker name={product.name} quantity={quantity} onChange={setQuantity} />
      <Button icon="cart" onClick={() => add(quantity)} disabled={!canAdd || isOutOfStock}>
        Add to cart
      </Button>
      <ErrorMessage error={error} />
      <p role="status">
        {inCart > 0 && (
          <>
            {inCart} in your cart{isFull && " (this is the maximum)"}. <Link to="/cart">Go to cart</Link>
          </>
        )}
      </p>
    </div>
  );
}
