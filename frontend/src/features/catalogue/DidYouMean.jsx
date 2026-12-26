import { Link } from "react-router";
import { useSuggestions } from "./catalogueHooks.js";
import { getSuggestionLink } from "./suggestions.js";

const MAX_LINKS = 3;

/** Links to what the customer probably wanted to type. Without a typing mistake there is nothing to show. */
export function DidYouMean({ text }) {
  const suggestions = useSuggestions(text).filter((suggestion) => suggestion.corrected);
  if (suggestions.length === 0) {
    return null;
  }
  return (
    <p className="did-you-mean">
      Did you mean{" "}
      {suggestions.slice(0, MAX_LINKS).map((suggestion, index) => (
        <span key={`${suggestion.type} ${suggestion.text}`}>
          {index > 0 && " or "}
          <Link to={getSuggestionLink(suggestion)}>{suggestion.text}</Link>
        </span>
      ))}
      ?
    </p>
  );
}
