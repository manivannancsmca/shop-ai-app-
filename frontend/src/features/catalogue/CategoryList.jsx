import { Link } from "react-router";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { CATEGORIES, categoryLink } from "./categories.js";

/** The round pictures on the start page. */
export function CategoryList() {
  return (
    <ul className="category-list">
      {CATEGORIES.map((category) => (
        <li key={category}>
          <Link to={categoryLink(category)}>
            <ProductPicture category={category} />
            {category}
          </Link>
        </li>
      ))}
    </ul>
  );
}
