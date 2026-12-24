import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { PromoBanner } from "../../shop/PromoBanner.jsx";
import { SectionTitle } from "../../shop/SectionTitle.jsx";
import { useProductSearch, useStock } from "./catalogueHooks.js";
import { categoryLink } from "./categories.js";
import { CategoryList } from "./CategoryList.jsx";
import { Hero } from "./Hero.jsx";
import { ProductGrid } from "./ProductGrid.jsx";

export function HomePage() {
  return (
    <>
      <title>Kadai</title>
      <Hero />
      <section>
        <SectionTitle title="Shop by category" to="/search" linkText="View all" />
        <CategoryList />
      </section>
      <div className="promo-row promo-row-wide-first">
        <PromoBanner tone="green" title="Not sure what fits you?" text="Ask Kadai in your own words. It knows our products and rules."
          to="/assistant" linkText="Ask Kadai" category="Laptops" pictureId={3} />
        <PromoBanner tone="peach" title="Like it? Keep it." text="Save products for later."
          to="/wishlist" linkText="Wishlist" category="Phones" pictureId={1} />
      </div>
      <InStockToday />
      <div className="promo-row">
        <PromoBanner tone="orange" title="Sound for your day" text="Earphones, headphones and speakers."
          to={categoryLink("Audio")} linkText="Shop audio" category="Audio" pictureId={3} />
        <PromoBanner tone="green" title="A better desk" text="Monitors for work, study and play."
          to={categoryLink("Monitors")} linkText="Shop monitors" category="Monitors" pictureId={3} />
      </div>
      <TrustList />
    </>
  );
}

function InStockToday() {
  const { data, error } = useProductSearch(new URLSearchParams({ size: "20" }));
  const products = data?.products ?? [];
  const stock = useStock(products.map((product) => product.id));
  // If the stock is not known, show the products anyway
  const inStock = products.filter((product) => !stock || stock.get(product.id) > 0).slice(0, 10);

  return (
    <section>
      <SectionTitle title="In stock today" to="/search" linkText="See all products" />
      <ErrorMessage error={error} />
      {!data && !error && <Loading />}
      {data && inStock.length === 0 && <EmptyState icon="box" text="There are no products yet." />}
      <ProductGrid products={inStock} stock={stock} />
    </section>
  );
}

/** Only things that are true for every order. Details that can change are in the help documents. */
function TrustList() {
  return (
    <ul className="trust-list">
      <TrustItem icon="truck" title="Free delivery" text="On every order" />
      <TrustItem icon="card" title="Secure payment" text="We never see your card" />
      <TrustItem icon="return" title="Returns" text="Start one from your order" />
      <TrustItem icon="chat" title="Ask Kadai" text="Answers from our help pages" />
    </ul>
  );
}

function TrustItem({ icon, title, text }) {
  return (
    <li>
      <Icon name={icon} />
      <p>
        <strong>{title}</strong>
        <br />
        {text}
      </p>
    </li>
  );
}
