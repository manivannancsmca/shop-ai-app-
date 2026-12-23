import { Link, useNavigate } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { useProductSearch, useStock } from "./catalogueHooks.js";
import { ProductGrid } from "./ProductGrid.jsx";

export function HomePage() {
  const { data, error } = useProductSearch(new URLSearchParams({ size: "20" }));
  const products = data?.products ?? [];
  const stock = useStock(products.map((product) => product.id));
  // If the stock is not known, show the products anyway
  const inStock = products.filter((product) => !stock || stock.get(product.id) > 0).slice(0, 8);

  return (
    <>
      <title>Kadai</title>
      <Hero />
      <section>
        <div className="section-title">
          <h2>In stock today</h2>
          <Link to="/search">See all products</Link>
        </div>
        <ErrorMessage error={error} />
        {data && inStock.length === 0 && <p>There are no products yet.</p>}
        <ProductGrid products={inStock} stock={stock} />
      </section>
    </>
  );
}

function Hero() {
  const navigate = useNavigate();

  function search(event) {
    event.preventDefault();
    navigate(`/search?q=${encodeURIComponent(new FormData(event.target).get("q"))}`);
  }

  return (
    <section className="hero">
      <div>
        <h1>Say what you need. Get the right gadget.</h1>
        <p>Laptops, phones, audio and more. We show live prices and stock.</p>
        <form className="hero-search" onSubmit={search}>
          <input name="q" aria-label="What do you need?" placeholder="Light laptop for college" required />
          <button className="button button-amber">Search</button>
        </form>
      </div>
      <ProductPicture category="Laptops" id={3} />
    </section>
  );
}
