import { Small } from "../../shared/productDrawings.jsx";
import { getCategoryLook } from "./categories.js";

/** The top of a category page: a small shop with an awning, and some products on the counter. */
export function CategoryHero({ category }) {
  const { text, goods } = getCategoryLook(category);
  return (
    <header className="category-hero">
      <div className="category-hero-text">
        <h1>{category}</h1>
        <p>{text}</p>
      </div>
      <div className="category-goods" aria-hidden="true">
        {goods.map((name) => (
          <svg key={name} viewBox="0 0 200 150">
            <Small name={name} x={100} y={75} size={1} />
          </svg>
        ))}
      </div>
    </header>
  );
}
