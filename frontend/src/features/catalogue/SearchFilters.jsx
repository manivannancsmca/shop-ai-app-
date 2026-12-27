import { useId, useState } from "react";
import { useLocation } from "react-router";
import { formatPrice } from "../../shared/formatters.js";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { useBrands, useCategoryNames } from "./catalogueHooks.js";

const LOWEST_PRICE = 0; // at this end of the slider there is no limit
const HIGHEST_PRICE = 1000; // here too, so it also finds products that cost more
const PRICE_STEP = 50;
const STARS = [4, 3, 2];

/**
 * The filters next to the results: product, category, price, stars, stock, new items and brand.
 * They are all in the address, see SearchPage. This component only shows and changes them.
 */
export function SearchFilters({ q, category, params, setFilters }) {
  const { state } = useLocation();
  const brands = useBrands(q, category);
  const categories = useCategoryNames();
  const chosenBrands = params.getAll("brand");
  const minPrice = Number(params.get("minPrice") ?? LOWEST_PRICE);
  const maxPrice = Number(params.get("maxPrice") ?? HIGHEST_PRICE);
  const inStock = params.get("inStock") === "true";
  const onlyNew = params.get("onlyNew") === "true";
  const [isOpen, setIsOpen] = useState(false); // only for phones. A big screen always shows the filters
  const bodyId = useId();

  // A new search from another place, for example from the menu: on a phone, show the products first
  const search = `${q}|${category}`;
  const [lastSearch, setLastSearch] = useState(search);
  if (search !== lastSearch) {
    setLastSearch(search);
    if (!state?.fromFilters) setIsOpen(false);
  }

  function searchProduct(event) {
    event.preventDefault();
    const text = new FormData(event.target).get("product").trim();
    setFilters({ q: text ? [text] : [] });
  }

  /** The other category has other brands, so forget the chosen ones. */
  function changeCategory(event) {
    const chosen = event.target.value;
    setFilters({ category: chosen ? [chosen] : [], brand: [] });
  }

  function toggleBrand(brand) {
    const next = chosenBrands.includes(brand) ? chosenBrands.filter((b) => b !== brand) : [...chosenBrands, brand];
    setFilters({ brand: next });
  }

  const chosen = getChosenFilters(params).length;

  return (
    <aside className="filters card" aria-label="Filters">
      <Button variant="white" icon="filter" aria-expanded={isOpen} aria-controls={bodyId} onClick={() => setIsOpen(!isOpen)}>
        Filters{chosen > 0 && ` (${chosen})`}
      </Button>
      <h2>Filters</h2>
      <div id={bodyId} className={isOpen ? "filters-body open" : "filters-body"}>
        <form className="filter-field" role="search" aria-label="Product" onSubmit={searchProduct}>
          <label htmlFor={`${bodyId}-product`}>Product</label>
          <div className="filter-search">
            {/* "key" makes a new input when the search changes outside, for example with the back button */}
            <input key={q} id={`${bodyId}-product`} name="product" type="search" defaultValue={q} maxLength={100}
              placeholder="Milk, rice..." autoComplete="off" />
            <button aria-label="Search this product">
              <Icon name="search" />
            </button>
          </div>
        </form>
        <label className="filter-field">
          Category
          <select value={category} onChange={changeCategory}>
            <option value="">All categories</option>
            {categories.map((name) => (
              <option key={name}>{name}</option>
            ))}
          </select>
        </label>
        <PriceSlider title="Lowest price" saved={minPrice} noLimit={LOWEST_PRICE}
          min={LOWEST_PRICE} max={HIGHEST_PRICE - PRICE_STEP} limit={(price) => Math.min(price, maxPrice - PRICE_STEP)}
          onSave={(price) => setFilters({ minPrice: price > LOWEST_PRICE ? [price] : [] })} />
        <PriceSlider title="Highest price" saved={maxPrice} noLimit={HIGHEST_PRICE}
          min={PRICE_STEP} max={HIGHEST_PRICE} limit={(price) => Math.max(price, minPrice + PRICE_STEP)}
          onSave={(price) => setFilters({ maxPrice: price < HIGHEST_PRICE ? [price] : [] })} />
        <label className="filter-field">
          Customer rating
          <select value={params.get("minRating") ?? ""}
            onChange={(event) => setFilters({ minRating: event.target.value ? [event.target.value] : [] })}>
            <option value="">All products</option>
            {STARS.map((stars) => (
              <option key={stars} value={stars}>{starsText(stars)}</option>
            ))}
          </select>
        </label>
        <div>
          <label className="checkbox">
            <input type="checkbox" checked={inStock} onChange={() => setFilters({ inStock: inStock ? [] : ["true"] })} />
            In stock only
          </label>
          <label className="checkbox">
            <input type="checkbox" checked={onlyNew} onChange={() => setFilters({ onlyNew: onlyNew ? [] : ["true"] })} />
            New items only
          </label>
        </div>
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

/**
 * Searches only when the customer lets go of the slider, not at every small step.
 * @param {{title: string, saved: number, noLimit: number, min: number, max: number,
 *   limit: (price: number) => number, onSave: (price: number) => void}} props
 *   noLimit: at this price the filter is off. limit: the lowest price must stay below the highest one
 */
function PriceSlider({ title, saved, noLimit, min, max, limit, onSave }) {
  const [price, setPrice] = useState(saved);
  const [lastSaved, setLastSaved] = useState(saved);

  // The price can also change outside: with the back button, or when the customer removes the filter
  if (saved !== lastSaved) {
    setLastSaved(saved);
    setPrice(saved);
  }

  function save() {
    if (price !== saved) onSave(price);
  }

  return (
    <label className="filter-field">
      <span className="price-text">
        {title} <strong>{price === noLimit ? "any" : formatPrice(price)}</strong>
      </span>
      <input type="range" min={min} max={max} step={PRICE_STEP} value={price}
        onChange={(event) => setPrice(limit(Number(event.target.value)))} onPointerUp={save} onKeyUp={save} />
    </label>
  );
}

/** One button for each chosen filter. A click removes it. Nothing if no filter is chosen. */
export function ChosenFilters({ params, setFilters }) {
  const chosen = getChosenFilters(params);
  if (chosen.length === 0) {
    return null;
  }
  return (
    <div className="chosen-filters" role="group" aria-label="Chosen filters">
      {chosen.map(({ text, without }) => (
        <button key={text} type="button" className="filter-chip" aria-label={`Remove filter: ${text}`}
          onClick={() => setFilters(without)}>
          {text} <Icon name="close" />
        </button>
      ))}
      <button type="button" className="link-button"
        onClick={() => setFilters(Object.assign({}, ...chosen.map(({ without }) => without), { brand: [] }))}>
        Remove all filters
      </button>
    </div>
  );
}

function starsText(stars) {
  return `${stars}+ stars`;
}

/**
 * What the customer chose, without the text of the search: that is the title of the page.
 * @returns {{text: string, without: Record<string, string[]>}[]} without: the change that removes this filter
 */
export function getChosenFilters(params) {
  const category = params.get("category");
  const minPrice = params.get("minPrice");
  const maxPrice = params.get("maxPrice");
  const minRating = params.get("minRating");
  const brands = params.getAll("brand");

  const chosen = [];
  // Without a search text, the category is the title of the page
  if (category && params.get("q")) chosen.push({ text: category, without: { category: [] } });
  if (params.get("inStock") === "true") chosen.push({ text: "In stock", without: { inStock: [] } });
  if (params.get("onlyNew") === "true") chosen.push({ text: "New items", without: { onlyNew: [] } });
  if (minPrice) chosen.push({ text: `From ${formatPrice(Number(minPrice))}`, without: { minPrice: [] } });
  if (maxPrice) chosen.push({ text: `Up to ${formatPrice(Number(maxPrice))}`, without: { maxPrice: [] } });
  if (minRating) chosen.push({ text: starsText(minRating), without: { minRating: [] } });
  for (const brand of brands) {
    chosen.push({ text: brand, without: { brand: brands.filter((other) => other !== brand) } });
  }
  return chosen;
}
