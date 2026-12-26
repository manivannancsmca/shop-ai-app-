import { Icon } from "../../shop/Icon.jsx";
import { DIRECTIONS, nextOrder } from "./columnOrder.js";

/**
 * The titles of a table. A click on a title sorts the list, see nextOrder.
 * @param {{columns: {title: string, sort?: string, kind?: string, className?: string}[], address: object}} props
 *   sort: the name of the column in the API. Without it, this column cannot sort. kind: see DIRECTIONS
 */
export function TableHead({ columns, address }) {
  const { sort, desc = false } = address.options;

  return (
    <thead>
      <tr>
        {columns.map((column) => {
          const isSorted = Boolean(column.sort) && column.sort === sort;
          return (
            <th key={column.title} className={column.className}
              aria-sort={isSorted ? (desc ? "descending" : "ascending") : undefined}>
              {column.sort ? (
                <button className="sort-button" onClick={() => address.change(nextOrder(column, address.options))}
                  title={isSorted ? `Now: ${DIRECTIONS[column.kind][desc ? 1 : 0]}` : `Sort by "${column.title}"`}>
                  {column.title}
                  <Icon name="up" />
                </button>
              ) : (
                column.title
              )}
            </th>
          );
        })}
      </tr>
    </thead>
  );
}

/** On a phone the table has no titles, so the admin chooses the order here. */
export function SortSelect({ columns, address }) {
  const { sort = "", desc = false } = address.options;

  function choose(event) {
    const [column, direction] = event.target.value.split(" ");
    address.change({ sort: column, desc: direction === "1" });
  }

  return (
    <label className="list-select sort-select">
      Sort by
      <select value={sort && `${sort} ${desc ? 1 : 0}`} onChange={choose}>
        <option value="">Usual order</option>
        {columns.filter((column) => column.sort).flatMap((column) =>
          DIRECTIONS[column.kind].map((direction, index) => (
            <option key={column.sort + index} value={`${column.sort} ${index}`}>
              {column.title}: {direction}
            </option>
          )),
        )}
      </select>
    </label>
  );
}
