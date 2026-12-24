import { useId, useState } from "react";
import { useNavigate, useSearchParams } from "react-router";
import { useSuggestions } from "../features/catalogue/catalogueHooks.js";
import { Icon } from "../shop/Icon.jsx";

export function SearchBox() {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const text = params.get("q") ?? "";
  const [typed, setTyped] = useState("");
  const suggestions = useSuggestions(typed);
  const listId = useId();

  function search(event) {
    event.preventDefault();
    const q = new FormData(event.target).get("q");
    navigate(`/search?q=${encodeURIComponent(q)}`);
  }

  // <datalist> shows the suggestions. The browser does the rest: mouse, arrow keys and screen reader.
  // "key" makes a new input when the address changes, so it always shows the current search
  return (
    <form className="search-box" role="search" onSubmit={search}>
      <input key={text} name="q" type="search" defaultValue={text} aria-label="Search products"
        placeholder="Say what you need, or a model number" maxLength={100} autoComplete="off" list={listId}
        onChange={(event) => setTyped(event.target.value)} />
      <datalist id={listId}>
        {suggestions.map((name) => (
          <option key={name} value={name} />
        ))}
      </datalist>
      <button className="button" aria-label="Search">
        <Icon name="search" />
      </button>
    </form>
  );
}
