import { useState } from "react";
import { Loading } from "../../shop/Loading.jsx";
import { useProducts, useStock } from "./catalogueHooks.js";
import { ProductGrid } from "./ProductGrid.jsx";
import { clearRecentIds, readRecentIds } from "./recentProducts.js";

/** The products that the customer opened before. Nothing for a new customer, or if no product can be loaded. */
export function RecentProducts() {
  const [ids, setIds] = useState(readRecentIds);
  const { products, isLoading } = useProducts(ids);
  const stock = useStock(products.map((product) => product.id));

  function clear() {
    clearRecentIds();
    setIds([]);
  }

  if (!isLoading && products.length === 0) {
    return null;
  }
  return (
    <section className="home-products">
      <div className="section-title">
        <h2>Recently viewed</h2>
        <button className="link-button" onClick={clear}>
          Clear<span className="visually-hidden"> the recently viewed products</span>
        </button>
      </div>
      {isLoading ? <Loading shape="products" count={ids.length} /> : <ProductGrid products={products} stock={stock} />}
    </section>
  );
}
