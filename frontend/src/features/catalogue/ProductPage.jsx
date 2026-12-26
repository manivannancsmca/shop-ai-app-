import { useEffect, useState } from "react";
import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { QuantityPicker } from "../../shared/QuantityPicker.jsx";
import { Breadcrumb } from "../../shop/Breadcrumb.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { SectionTitle } from "../../shop/SectionTitle.jsx";
import { useAddToCart } from "../cart/cartHooks.js";
import { useRatings } from "../reviews/reviewHooks.js";
import { Reviews } from "../reviews/Reviews.jsx";
import { Stars } from "../reviews/Stars.jsx";
import { countStep } from "../visits/visits.js";
import { WishlistButton } from "../wishlist/WishlistButton.jsx";
import { useMatches, useProduct, useStock } from "./catalogueHooks.js";
import { categoryLink } from "./categories.js";
import { ProductGrid } from "./ProductGrid.jsx";
import { StockText } from "./StockText.jsx";

export function ProductPage() {
  const { id } = useParams();
  const { data: product, error } = useProduct(id);

  useEffect(() => {
    if (product) {
      countStep("PRODUCT_VIEW");
    }
  }, [product]);

  if (error) {
    return <ErrorMessage error={error} />;
  }
  if (!product) {
    return <Loading />;
  }
  return (
    <>
      <title>{`${product.name} | Kadai`}</title>
      <Breadcrumb links={[{ to: "/", text: "Home" }, { to: categoryLink(product.category), text: product.category }]}
        current={product.name} />
      <div className="product-layout">
        <ProductPicture name={product.name} category={product.category} photoId={product.photoId} />
        <div className="product-title">
          <h1>{product.name}</h1>
          <RatingLink productId={product.id} />
          <p>{product.description}</p>
        </div>
        <section className="card buy-box" aria-label="Buy">
          <p>
            <span className="big-price">{formatPrice(product.price, product.currency)}</span>{" "}
            <span className="quiet">Tax included</span>
          </p>
          <AddToCart key={product.id} product={product} />
          <WishlistButton key={`wishlist-${product.id}`} productId={product.id} />
          <ul className="summary-notes">
            <li>
              <Icon name="truck" /> Free delivery on every order
            </li>
            <li>
              <Icon name="shield" /> You pay on the secure page of the payment provider
            </li>
          </ul>
        </section>
        <section className="product-facts">
          <h2>Details</h2>
          <dl>
            {Object.entries(product.attributes).map(([name, value]) => (
              <Fact key={name} name={name} value={value} />
            ))}
            <Fact name="Item number" value={product.sku} />
          </dl>
        </section>
      </div>
      <GoesWellWith productId={product.id} />
      <Reviews key={product.id} productId={product.id} />
    </>
  );
}

function Fact({ name, value }) {
  return (
    <div>
      <dt>{name}</dt>
      <dd>{value}</dd>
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
    <section className="home-products">
      <SectionTitle title="Goes well with" />
      <ProductGrid products={matches} stock={stock} />
    </section>
  );
}

function AddToCart({ product }) {
  const [quantity, setQuantity] = useState(1);
  const stock = useStock([product.id]);
  const { add, canAdd, inCart, isFull, error } = useAddToCart(product.id);
  const isOutOfStock = stock && !stock.get(product.id);

  return (
    <>
      <StockText stock={stock} productId={product.id} />
      <div className="add-to-cart">
        <QuantityPicker name={product.name} quantity={quantity} onChange={setQuantity} />
        <Button icon="cart" onClick={() => add(quantity)} disabled={!canAdd || isOutOfStock}>
          Add to cart
        </Button>
      </div>
      <ErrorMessage error={error} />
      <p role="status">
        {inCart > 0 && (
          <>
            {inCart} in your cart{isFull && " (this is the maximum)"}. <Link to="/cart">Go to cart</Link>
          </>
        )}
      </p>
    </>
  );
}
