import { Button } from "./Button.jsx";

/**
 * Nothing if there is only one page.
 * @param {{label?: string, page: number, size: number, total: number, onChange: (page: number) => void,
 *   previousText?: string, nextText?: string}} props the first page is 0
 */
export function Pagination({ label = "Pages", page, size, total, onChange, previousText = "Previous", nextText = "Next" }) {
  const pages = Math.ceil(total / size);
  if (pages <= 1) {
    return null;
  }
  return (
    <nav className="pages" aria-label={label}>
      <Button variant="white" disabled={page === 0} onClick={() => onChange(page - 1)}>
        {previousText}
      </Button>
      <span>
        Page {page + 1} of {pages}
      </span>
      <Button variant="white" disabled={page + 1 >= pages} onClick={() => onChange(page + 1)}>
        {nextText}
      </Button>
    </nav>
  );
}
