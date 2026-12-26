import { Link } from "react-router";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { CATEGORIES, CATEGORY_LOOKS, categoryLink } from "./categories.js";

/**
 * The round pictures on the start page and below a category.
 * @param {{without?: string}} props without: the category that the customer sees already
 */
export function CategoryList({ without }) {
  return (
    <ul className="category-list">
      {CATEGORIES.filter((category) => category !== without).map((category) => (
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
