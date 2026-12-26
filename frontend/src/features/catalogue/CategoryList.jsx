import { Link } from "react-router";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { CATEGORY_LOOKS, categoryLink } from "./categories.js";

/**
 * The round pictures of some categories.
 * @param {{categories: string[]}} props names from categories.js
 */
export function CategoryList({ categories }) {
  return (
    <ul className="category-list">
      {categories.map((category) => (
        <li key={category} className={`tone-${CATEGORY_LOOKS[category].tone}`}>
          <Link to={categoryLink(category)}>
            <ProductPicture category={category} />
            {category}
          </Link>
        </li>
      ))}
    </ul>
  );
}
