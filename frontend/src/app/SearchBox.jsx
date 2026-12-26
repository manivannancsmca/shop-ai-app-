import { useState } from "react";
import { useNavigate, useSearchParams } from "react-router";
import { useSuggestions } from "../features/catalogue/catalogueHooks.js";
import { getSuggestionLink, SUGGESTION_LOOKS } from "../features/catalogue/suggestions.js";
import { Icon } from "../shop/Icon.jsx";
import { SuggestInput } from "../shop/SuggestInput.jsx";

export function SearchBox() {
  const [params] = useSearchParams();
  const text = params.get("q") ?? "";
  // "key" makes a new form when the address changes, so it always shows the current search
  return <SearchForm key={text} searchedText={text} />;
}

function SearchForm({ searchedText }) {
  const navigate = useNavigate();
  const [text, setText] = useState(searchedText);
  const suggestions = useSuggestions(text).map((suggestion) => ({ ...suggestion, ...SUGGESTION_LOOKS[suggestion.type] }));

  function search(event) {
    event.preventDefault();
    const q = new FormData(event.target).get("q").trim();
    navigate(`/search?q=${encodeURIComponent(q)}`);
  }

  function open(suggestion) {
    setText(suggestion.type === "PRODUCT" ? suggestion.text : ""); // the page of a category has no search words
    navigate(getSuggestionLink(suggestion));
  }

  return (
    <form className="search-box" role="search" onSubmit={search}>
      <SuggestInput text={text} onTextChange={setText} suggestions={suggestions} onChoose={open}
        aria-label="Search products" placeholder="Search for fruits, milk, snacks..." maxLength={100} />
      <button className="button" aria-label="Search">
        <Icon name="search" />
      </button>
    </form>
  );
}
