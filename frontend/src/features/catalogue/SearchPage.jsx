import { useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { Pagination } from "../../shop/Pagination.jsx";
import { SectionTitle } from "../../shop/SectionTitle.jsx";
import { useCategoryNames, useProductSearch, useStock } from "./catalogueHooks.js";
import { getCategoryLook, MAIN_CATEGORIES } from "./categories.js";
import { CategoryHero } from "./CategoryHero.jsx";
import { CategoryList } from "./CategoryList.jsx";
import { DidYouMean } from "./DidYouMean.jsx";
import { ProductGrid } from "./ProductGrid.jsx";
import { ChosenFilters, SearchFilters } from "./SearchFilters.jsx";

const PAGE_SIZE = 40; // full rows with 10, 8, 5, 4 or 2 products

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

  /**
   * Changes some filters and goes back to the first page.
   * @param {Record<string, string[]>} changes for example { brand: ["Amul", "Nestle"], minPrice: [] }. An empty list removes the filter
   */
  function setFilters(changes) {
    const next = new URLSearchParams(params);
    next.delete("page");
    for (const [name, values] of Object.entries(changes)) {
      next.delete(name);
      values.forEach((value) => next.append(name, value));
    }
    // "fromFilters": on a phone, the filters stay open while the customer chooses several of them
    setParams(next, { preventScrollReset: true, state: { fromFilters: true } });
  }

  function goToPage(number) {
    const next = new URLSearchParams(params);
    next.set("page", number);
    setParams(next);
  }

  const categories = useCategoryNames();
  const title = q || category || "All products";
  // Only a category without search words has its own look. Undefined for all other searches
  const look = q || !categories.includes(category) ? undefined : getCategoryLook(category);
  return (
    <div className={look ? `search-layout category-page tone-${look.tone}` : "search-layout"}>
      <title>{`${title} | Kadai`}</title>
      {look && <CategoryHero category={category} />}
      <SearchFilters q={q} category={category} params={params} setFilters={setFilters} />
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
            <select value={params.get("sort") ?? "BEST_MATCH"} onChange={(event) => setFilters({ sort: [event.target.value] })}>
              <option value="BEST_MATCH">Best match</option>
              <option value="NEWEST_FIRST">Newest first</option>
              <option value="BEST_RATED">Best rated</option>
              <option value="PRICE_LOW_TO_HIGH">Price: low to high</option>
              <option value="PRICE_HIGH_TO_LOW">Price: high to low</option>
            </select>
          </label>
        </div>
        <ChosenFilters params={params} setFilters={setFilters} />
        <ErrorMessage error={error} />
        {!data && !error && <Loading shape="products" count={16} />}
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
