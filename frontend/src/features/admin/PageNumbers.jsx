import { formatNumber } from "../../shared/formatters.js";
import { Icon } from "../../shop/Icon.jsx";
import { pageNumbers } from "./pageNumbers.js";

const SIZES = [10, 20, 50, 100];

/**
 * Below a list: which rows we see, how many on a page, and the page numbers.
 * @param {{list: {page: number, size: number, total: number, hasMore?: boolean},
 *   onPage: (page: number) => void, onSize: (size: number) => void}} props
 */
export function PageNumbers({ list: { page, size, total, hasMore }, onPage, onSize }) {
  const pages = Math.max(1, Math.ceil(total / size));
  const first = page * size + 1;
  const last = Math.min(total, first + size - 1);
  return (
    <div className="list-foot">
      <p>
        <strong>
          {formatNumber(first)}–{formatNumber(last)}
        </strong>{" "}
        of {formatNumber(total)}
        {hasMore && "+"}
      </p>
      <label>
        Rows
        <select value={size} onChange={(event) => onSize(Number(event.target.value))}>
          {SIZES.map((number) => (
            <option key={number}>{number}</option>
          ))}
        </select>
      </label>
      <nav className="page-numbers" aria-label="Pages">
        <button className="previous" aria-label="Previous page" disabled={page === 0} onClick={() => onPage(page - 1)}>
          <Icon name="down" />
        </button>
        {pageNumbers(page, pages).map((number, i) =>
          number === null ? (
            <span key={`gap-${i}`}>…</span>
          ) : (
            <button key={number} aria-label={`Page ${number + 1}`} aria-current={number === page ? "page" : undefined}
              onClick={() => onPage(number)}>
              {formatNumber(number + 1)}
            </button>
          ),
        )}
        <button className="next" aria-label="Next page" disabled={page + 1 >= pages} onClick={() => onPage(page + 1)}>
          <Icon name="down" />
        </button>
      </nav>
    </div>
  );
}
