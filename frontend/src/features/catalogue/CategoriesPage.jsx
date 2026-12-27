import { useCategoryNames } from "./catalogueHooks.js";
import { CategoryList } from "./CategoryList.jsx";

/** All categories of the shop. The header and the start page show only the first ones. */
export function CategoriesPage() {
  const categories = useCategoryNames();
  return (
    <>
      <title>All categories | Kadai</title>
      <h1>All categories</h1>
      <CategoryList categories={categories} />
    </>
  );
}
