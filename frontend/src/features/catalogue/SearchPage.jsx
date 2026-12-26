import { useId, useState } from "react";
import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatPrice } from "../../shared/formatters.js";
import { Button } from "../../shop/Button.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { Pagination } from "../../shop/Pagination.jsx";
import { useProductSearch, useStock } from "./catalogueHooks.js";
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
  const { data, error } = useProductSearch(searchParams);
  const stock = useStock((data?.products ?? []).map((product) => product.id));

  /** Changes one filter and goes back to the first page. */
  function setFilter(name, values) {
    const next = new URLSearchParams(params);
    next.delete(name);
    next.delete("page");
    values.forEach((value) => next.append(name, value));
    setParams(next, { preventScrollReset: true });
  }

  function goToPage(number) {
    const next = new URLSearchParams(params);
    next.set("page", number);
    setParams(next);
  }

  const title = q || category || "All products";
  return (
    <div className="search-layout">
      <title>{`${title} | Kadai`}</title>
      <Filters key={`${q}|${category}`} q={q} category={category} params={params} setFilter={setFilter} />
      <section>
        <div className="section-title">
          <div>
            <h1>{title}</h1>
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
        <ErrorMessage error={error} />
        {!data && !error && <Loading />}
        {data?.limited && (
          <p className="notice">
            Our search has a problem at the moment, so you see a simple list. Search with one exact word, for example milk, or choose a category.
          </p>
        )}
        {data?.onlySimilar && <p className="notice">No product has these words. Maybe one of these is what you mean:</p>}
        {data?.total === 0 && <EmptyState icon="search" text="We found nothing. Try other words or fewer filters." />}
        <ProductGrid products={data?.products ?? []} stock={stock} />
        {data && <Pagination page={page} size={PAGE_SIZE} total={data.total} onChange={goToPage} />}
      </section>
    </div>
  );
}

const HIGHEST_PRICE = 1000; // at the end of the slider there is no price limit

function Filters({ q, category, params, setFilter }) {
  const brands = useBrands(q, category);
  const chosenBrands = params.getAll("brand");
  const [price, setPrice] = useState(Number(params.get("maxPrice") ?? HIGHEST_PRICE));
  const [isOpen, setIsOpen] = useState(false); // only for phones. A big screen always shows the filters
  const bodyId = useId();

  function toggleBrand(brand) {
    const next = chosenBrands.includes(brand) ? chosenBrands.filter((b) => b !== brand) : [...chosenBrands, brand];
    setFilter("brand", next);
  }

  /** Search only when the customer lets go of the slider, not at every small step. */
  function savePrice() {
    setFilter("maxPrice", price < HIGHEST_PRICE ? [price] : []);
  }

  return (
    <aside className="filters card" aria-label="Filters">
      <Button variant="white" icon="filter" aria-expanded={isOpen} aria-controls={bodyId} onClick={() => setIsOpen(!isOpen)}>
        Filters
      </Button>
      <div id={bodyId} className={isOpen ? "filters-body open" : "filters-body"}>
        <label>
          Highest price: {price < HIGHEST_PRICE ? formatPrice(price) : "any"}
          <input type="range" min="50" max={HIGHEST_PRICE} step="50" value={price}
            onChange={(event) => setPrice(Number(event.target.value))} onPointerUp={savePrice} onKeyUp={savePrice} />
        </label>
        {brands.length > 0 && (
          <fieldset>
            <legend>Brand</legend>
            {brands.map((brand) => (
              <label key={brand} className="checkbox">
                <input type="checkbox" checked={chosenBrands.includes(brand)} onChange={() => toggleBrand(brand)} />
                {brand}
              </label>
            ))}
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
