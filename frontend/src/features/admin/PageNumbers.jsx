import { useState } from "react";
import { formatNumber } from "../../shared/formatters.js";
import { Icon } from "../../shop/Icon.jsx";
import { pageNumbers, readPage } from "./pageNumbers.js";

const SIZES = [10, 20, 50, 100];

/**
 * Below a list: which rows we see, how many on a page, and the way to the other pages.
 * @param {{list: {page: number, size: number, total: number, hasMore?: boolean},
 *   onChange: (changes: {page: number, size?: number}) => void}} props
 */
export function PageNumbers({ list: { page, size, total, hasMore }, onChange }) {
  const pages = Math.max(1, Math.ceil(total / size));
  const first = page * size + 1;
  const last = Math.min(total, first + size - 1);

  /** The first row that we see now stays on the screen. */
  function changeSize(event) {
    const newSize = Number(event.target.value);
    onChange({ size: newSize, page: Math.floor((first - 1) / newSize) });
  }

  return (
    <div className="list-foot">
      <p>
        <strong>
          {formatNumber(first)}–{formatNumber(last)}
        </strong>{" "}
        of {formatNumber(total)}
        {hasMore && "+"}
      </p>
      {total > SIZES[0] && (
        <label>
          Rows per page
          <select value={size} onChange={changeSize}>
            {SIZES.map((number) => (
              <option key={number}>{number}</option>
            ))}
          </select>
        </label>
      )}
      {pages > 1 && (
        <nav className="page-numbers" aria-label="Pages">
          <PageInput page={page} pages={pages} onPage={(number) => onChange({ page: number })} />
          <button className="page-step previous" disabled={page === 0} onClick={() => onChange({ page: page - 1 })}>
            <Icon name="down" />
            Previous
          </button>
          {pageNumbers(page, pages).map((number, i) =>
            number === null ? (
              <span className="page-number" key={`gap-${i}`}>…</span>
            ) : (
              <button className="page-number" key={number} aria-label={`Page ${number + 1}`}
                aria-current={number === page ? "page" : undefined} onClick={() => onChange({ page: number })}>
                {formatNumber(number + 1)}
              </button>
            ),
          )}
          <button className="page-step next" disabled={page + 1 >= pages} onClick={() => onChange({ page: page + 1 })}>
            Next
            <Icon name="down" />
          </button>
        </nav>
      )}
    </div>
  );
}

/** "Page [3] of 62": write a number and press Enter. A phone shows this and not the page numbers. */
function PageInput({ page, pages, onPage }) {
  const [typed, setTyped] = useState(String(page + 1));
  const [lastPage, setLastPage] = useState(page);

  // Another page is open, for example after a click on "Next"
  if (page !== lastPage) {
    setLastPage(page);
    setTyped(String(page + 1));
  }

  function submit(event) {
    event.preventDefault();
    const chosen = readPage(typed, pages) ?? page;
    setTyped(String(chosen + 1)); // 99 of 62 is 62, and a word is the old page
    if (chosen !== page) onPage(chosen);
  }

  return (
    // A few pages all have a button, so a big screen does not need this
    <form className={pages > 7 ? "page-input" : "page-input few-pages"} onSubmit={submit}>
      <label>
        Page
        <input value={typed} onChange={(event) => setTyped(event.target.value)} inputMode="numeric" autoComplete="off" maxLength={6}
          aria-label={`Page, 1 to ${pages}`} onFocus={(event) => event.target.select()} />
      </label>
      of {formatNumber(pages)}
    </form>
  );
}
