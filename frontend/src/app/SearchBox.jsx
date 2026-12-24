import { useNavigate, useSearchParams } from "react-router";
import { Icon } from "../shop/Icon.jsx";

export function SearchBox() {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const text = params.get("q") ?? "";

  function search(event) {
    event.preventDefault();
    const q = new FormData(event.target).get("q");
    navigate(`/search?q=${encodeURIComponent(q)}`);
  }

  // "key" makes a new input when the address changes, so it always shows the current search
  return (
    <form className="search-box" role="search" onSubmit={search}>
      <input key={text} name="q" type="search" defaultValue={text} aria-label="Search products"
        placeholder="Search by name or model number" />
      <button className="button" aria-label="Search">
        <Icon name="search" />
      </button>
    </form>
  );
}
