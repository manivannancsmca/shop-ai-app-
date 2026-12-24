import { useState } from "react";
import { Link, useParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { QuantityPicker } from "../../shared/QuantityPicker.jsx";
import { useCart, useSetQuantity } from "../cart/cartHooks.js";
import { Reviews } from "../reviews/Reviews.jsx";
import { WishlistButton } from "../wishlist/WishlistButton.jsx";
import { useProduct, useStock } from "./catalogueHooks.js";
import { StockText } from "./StockText.jsx";

export function ProductPage() {
  const { id } = useParams();
  const { data: product, error } = useProduct(id);

  if (error) {
    return <ErrorMessage error={error} />;
  }
  if (!product) {
    return <p>Loading...</p>;
  }
  return (
    <>
      <title>{`${product.name} | Kadai`}</title>
      <nav className="breadcrumb" aria-label="Where am I?">
        <Link to="/">Home</Link> /{" "}
        <Link to={`/search?category=${encodeURIComponent(product.category)}`}>{product.category}</Link> / {product.name}
      </nav>
      <div className="product-layout">
        <ProductPicture category={product.category} id={product.id} photoId={product.photoId} />
        <div>
          <h1>{product.name}</h1>
          <p className="quiet">
            {product.description} Model {product.sku}.
          </p>
          <p>
            <span className="big-price">{formatPrice(product.price, product.currency)}</span> Tax included
          </p>
          <AddToCart key={product.id} product={product} />
          <WishlistButton key={`wishlist-${product.id}`} productId={product.id} />
        </div>
      </div>
      <section>
        <h2>Specifications</h2>
        <dl className="specifications">
          {Object.entries(product.attributes).map(([name, value]) => (
            <div key={name}>
              <dt>{name}</dt>
              <dd>{value}</dd>
            </div>
          ))}
        </dl>
      </section>
      <Reviews key={product.id} productId={product.id} />
    </>
  );
}

function AddToCart({ product }) {
  const [quantity, setQuantity] = useState(1);
  const stock = useStock([product.id]);
  const { data: cart } = useCart();
  const saveQuantity = useSetQuantity();

  const isOutOfStock = stock && !stock.get(product.id);
  const inCart = cart?.items.find((item) => item.productId === product.id)?.quantity ?? 0;

  function addToCart() {
    // The API sets the new quantity, so we add the number that is already in the cart
    saveQuantity.mutate({ productId: product.id, quantity: Math.min(inCart + quantity, 10) });
  }

  return (
    <>
      <StockText stock={stock} productId={product.id} />
      <div className="add-to-cart">
        <QuantityPicker name={product.name} quantity={quantity} onChange={setQuantity} />
        <button className="button" onClick={addToCart} disabled={!cart || isOutOfStock || inCart >= 10 || saveQuantity.isPending}>
          Add to cart
        </button>
      </div>
      <ErrorMessage error={saveQuantity.error} />
      <p role="status">
        {inCart > 0 && (
          <>
            {inCart} in your cart{inCart >= 10 && " (this is the maximum)"}. <Link to="/cart">Go to cart</Link>
          </>
        )}
      </p>
    </>
  );
}
