import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { PromoBanner } from "../../shop/PromoBanner.jsx";
import { SectionTitle } from "../../shop/SectionTitle.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { useProductSearch, useStock } from "./catalogueHooks.js";
import { categoryLink, MAIN_CATEGORIES } from "./categories.js";
import { CategoryList } from "./CategoryList.jsx";
import { Hero } from "./Hero.jsx";
import { ProductGrid } from "./ProductGrid.jsx";
import { RecentProducts } from "./RecentProducts.jsx";

export function HomePage() {
  const { isSignedIn } = useAuth();
  return (
    <>
      <title>Kadai</title>
      <div className="hero-row">
        <Hero />
        <PromoBanner tone="peach" title="Not sure what to buy?" text="Ask Kadai in your own words."
          to="/assistant" linkText="Ask Kadai" picture="Snacks & Chocolates" />
      </div>
      <HomeProducts>
        <section>
          <SectionTitle title="Shop by category" to="/categories" linkText="All categories" />
          <CategoryList categories={MAIN_CATEGORIES} />
        </section>
        <div className="promo-row">
          <PromoBanner tone="green" title="Fresh and healthy" text="Fruits and vegetables for every day."
            to={categoryLink("Fruits & Vegetables")} linkText="Shop fresh" picture="Fruits & Vegetables" />
          <PromoBanner tone="orange" title="Start the day well" text="Bread and rolls for your breakfast."
            to={categoryLink("Bakery")} linkText="Shop bakery" picture="Bakery" />
          <PromoBanner tone="green" title="Milk, eggs and more" text="The things you need every week."
            to={categoryLink("Dairy & Eggs")} linkText="Shop dairy" picture="Dairy & Eggs" />
        </div>
        {/* The key makes it read the list again after a sign-out, because the list is empty then */}
        <RecentProducts key={isSignedIn} />
      </HomeProducts>
      <TrustList />
    </>
  );
}

const ROW_SIZE = 10; // the same number as in .home-products in compact.css

/** Two rows of products, loaded only once. "children" is between them, so the first row is near the top of the page. */
function HomeProducts({ children }) {
  const { data, error } = useProductSearch(new URLSearchParams({ size: "40" }));
  const products = data?.products ?? [];
  const stock = useStock(products.map((product) => product.id));
  // If the stock is not known, show the products anyway
  const inStock = products.filter((product) => !stock || stock.get(product.id) > 0);
  const firstRow = inStock.slice(0, ROW_SIZE);
  const secondRow = inStock.slice(ROW_SIZE, ROW_SIZE * 2);

  return (
    <>
      <section className="home-products">
        <SectionTitle title="In stock today" to="/search" linkText="See all products" />
        <ErrorMessage error={error} />
        {!data && !error && <Loading shape="products" count={ROW_SIZE} />}
        {data && inStock.length === 0 && <EmptyState icon="box" text="There are no products yet." />}
        <ProductGrid products={firstRow} stock={stock} />
      </section>
      {children}
      {secondRow.length > 0 && (
        <section className="home-products">
          <SectionTitle title="Recommended for you" to="/search" linkText="View all" />
          <ProductGrid products={secondRow} stock={stock} />
        </section>
      )}
    </>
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
