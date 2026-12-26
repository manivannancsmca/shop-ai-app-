import { useId, useState } from "react";
import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { Button } from "../../shop/Button.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { Pagination } from "../../shop/Pagination.jsx";
import { SectionTitle } from "../../shop/SectionTitle.jsx";
import { useProductSearch, useStock } from "./catalogueHooks.js";
import { CATEGORY_LOOKS, MAIN_CATEGORIES } from "./categories.js";
import { CategoryHero } from "./CategoryHero.jsx";
import { CategoryList } from "./CategoryList.jsx";
import { DidYouMean } from "./DidYouMean.jsx";
import { ProductGrid } from "./ProductGrid.jsx";

const PAGE_SIZE = 24; // full rows with 8, 6, 4, 3 or 2 products

/**
 * All filters are in the address, for example /search?q=milk&brand=Green%20Valley.
 * So the back button works, and a customer can send the link to a friend.
 */
export function SearchPage() {
  const [params, setParams] = useSearchParams();
  const q = params.get("q") ?? "";
  const category = params.get("category") ?? "";
  const page = Number(params.get("page") ?? 0);

  const searchParams = new URLSearchParams(params);
  searchParams.set("size", PAGE_SIZE);
  const { data, error, isPlaceholderData } = useProductSearch(searchParams);
  const stock = useStock((data?.products ?? []).map((product) => product.id));

  /** Changes one filter and goes back to the first page. */
  function setFilter(name, values) {
    const next = new URLSearchParams(params);
    next.delete(name);
    next.delete("page");
    values.forEach((value) => next.append(name, value));
    setParams(next, { preventScrollReset: true });
  }

  function removeAllFilters() {
    const next = new URLSearchParams(params);
    ["brand", "maxPrice", "page"].forEach((name) => next.delete(name));
    setParams(next, { preventScrollReset: true });
  }

  function goToPage(number) {
    const next = new URLSearchParams(params);
    next.set("page", number);
    setParams(next);
  }

  const title = q || category || "All products";
  // Only a category without search words has its own look. Undefined for all other searches
  const look = q ? undefined : CATEGORY_LOOKS[category];
  return (
    <div className={look ? `search-layout category-page tone-${look.tone}` : "search-layout"}>
      <title>{`${title} | Kadai`}</title>
      {look && <CategoryHero category={category} />}
      <Filters key={`${q}|${category}`} q={q} category={category} params={params} setFilter={setFilter} />
      <section>
        <div className="section-title">
          <div>
            {!look && <h1>{title}</h1>}
            <p className="quiet" role="status">
              {data && `${data.total} ${data.total === 1 ? "product" : "products"}`}
            </p>
          </div>
          <label>
            Sort by{" "}
            <select value={params.get("sort") ?? "BEST_MATCH"} onChange={(event) => setFilter("sort", [event.target.value])}>
              <option value="BEST_MATCH">Best match</option>
              <option value="PRICE_LOW_TO_HIGH">Price: low to high</option>
              <option value="PRICE_HIGH_TO_LOW">Price: high to low</option>
            </select>
          </label>
        </div>
        <ChosenFilters params={params} setFilter={setFilter} onRemoveAll={removeAllFilters} />
        <ErrorMessage error={error} />
        {!data && !error && <Loading />}
        {data?.limited && (
          <p className="notice">
            Our search has a problem at the moment, so you see a simple list. Search with one exact word, for example milk, or choose a category.
          </p>
        )}
        {q && data && <DidYouMean key={q} text={q} />}
        {data?.onlySimilar && <p className="notice">No product has these words. Maybe one of these is what you mean:</p>}
        {data?.total === 0 && <EmptyState icon="search" text="We found nothing. Try other words or fewer filters." />}
        <div className="search-results" aria-busy={isPlaceholderData}>
          <ProductGrid products={data?.products ?? []} stock={stock} />
        </div>
        {data && <Pagination page={page} size={PAGE_SIZE} total={data.total} onChange={goToPage} />}
      </section>
      {look && (data || error) && (
        <section>
          <SectionTitle title="Other categories" to="/categories" linkText="All categories" />
          <CategoryList categories={MAIN_CATEGORIES.filter((other) => other !== category)} />
        </section>
      )}
    </div>
  );
}

/** One button for each chosen filter. A click removes it. Nothing if no filter is chosen. */
function ChosenFilters({ params, setFilter, onRemoveAll }) {
  const brands = params.getAll("brand");
  const maxPrice = params.get("maxPrice");
  if (brands.length === 0 && !maxPrice) {
    return null;
  }
  return (
    <div className="chosen-filters" role="group" aria-label="Chosen filters">
      {maxPrice && <FilterChip text={`Up to ${formatPrice(Number(maxPrice))}`} onRemove={() => setFilter("maxPrice", [])} />}
      {brands.map((brand) => (
        <FilterChip key={brand} text={brand} onRemove={() => setFilter("brand", brands.filter((b) => b !== brand))} />
      ))}
      <button type="button" className="link-button" onClick={onRemoveAll}>
        Remove all filters
      </button>
    </div>
  );
}

function FilterChip({ text, onRemove }) {
  return (
    <button type="button" className="filter-chip" aria-label={`Remove filter: ${text}`} onClick={onRemove}>
      {text} <Icon name="close" />
    </button>
  );
}

const HIGHEST_PRICE = 1000; // at the end of the slider there is no price limit

function Filters({ q, category, params, setFilter }) {
  const brands = useBrands(q, category);
  const chosenBrands = params.getAll("brand");
  const savedPrice = Number(params.get("maxPrice") ?? HIGHEST_PRICE);
  const [price, setPrice] = useState(savedPrice);
  const [lastSavedPrice, setLastSavedPrice] = useState(savedPrice);
  const [isOpen, setIsOpen] = useState(false); // only for phones. A big screen always shows the filters
  const bodyId = useId();

  // The price can also change outside: with the back button, or when the customer removes the filter
  if (savedPrice !== lastSavedPrice) {
    setLastSavedPrice(savedPrice);
    setPrice(savedPrice);
  }

  function toggleBrand(brand) {
    const next = chosenBrands.includes(brand) ? chosenBrands.filter((b) => b !== brand) : [...chosenBrands, brand];
    setFilter("brand", next);
  }

  /** Search only when the customer lets go of the slider, not at every small step. */
  function savePrice() {
    if (price !== savedPrice) {
      setFilter("maxPrice", price < HIGHEST_PRICE ? [price] : []);
    }
  }

  const chosen = chosenBrands.length + (savedPrice < HIGHEST_PRICE ? 1 : 0);

  return (
    <aside className="filters card" aria-label="Filters">
      <Button variant="white" icon="filter" aria-expanded={isOpen} aria-controls={bodyId} onClick={() => setIsOpen(!isOpen)}>
        Filters{chosen > 0 && ` (${chosen})`}
      </Button>
      <h2>Filters</h2>
      <div id={bodyId} className={isOpen ? "filters-body open" : "filters-body"}>
        <label>
          <span className="price-text">
            Highest price <strong>{price < HIGHEST_PRICE ? formatPrice(price) : "any"}</strong>
          </span>
          <input type="range" min="50" max={HIGHEST_PRICE} step="50" value={price}
            onChange={(event) => setPrice(Number(event.target.value))} onPointerUp={savePrice} onKeyUp={savePrice} />
        </label>
        {brands.length > 0 && (
          <fieldset>
            <legend>Brand</legend>
            <div className="brand-list">
              {brands.map((brand) => (
                <label key={brand} className="checkbox">
                  <input type="checkbox" checked={chosenBrands.includes(brand)} onChange={() => toggleBrand(brand)} />
                  {brand}
                </label>
              ))}
            </div>
          </fieldset>
        )}
      </div>
    </aside>
  );
}

/** The brands of the first 100 results, without looking at the other filters. */
function useBrands(q, category) {
  const params = new URLSearchParams({ size: "100" });
  if (q) params.set("q", q);
  if (category) params.set("category", category);
  const { data } = useProductSearch(params);
  return [...new Set((data?.products ?? []).map((product) => product.brand))].sort();
}
