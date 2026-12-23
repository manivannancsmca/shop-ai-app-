import { useSearchParams } from "react-router";

/** The page number is in the address, so the back button works. */
export function PageButtons({ list }) {
  const [params, setParams] = useSearchParams();
  const pages = Math.ceil(list.total / list.size);

  function goTo(page) {
    const next = new URLSearchParams(params);
    next.set("page", page);
    setParams(next);
  }

  if (pages <= 1 && list.page === 0) {
    return null;
  }
  return (
    <nav className="pages" aria-label="Pages">
      <button className="button button-white" disabled={list.page === 0} onClick={() => goTo(list.page - 1)}>
        Previous
      </button>
      <span>
        Page {list.page + 1} of {pages}
      </span>
      <button className="button button-white" disabled={list.page + 1 >= pages} onClick={() => goTo(list.page + 1)}>
        Next
      </button>
    </nav>
  );
}
