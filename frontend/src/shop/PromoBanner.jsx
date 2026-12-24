import { Link } from "react-router";
import { ProductPicture } from "../shared/ProductPicture.jsx";
import { Button } from "./Button.jsx";
import { Icon } from "./Icon.jsx";

/**
 * A coloured banner with a link. picture is the name of a category, for example "Bakery".
 * @param {{tone: "green" | "orange" | "peach", title: string, text: string, to: string, linkText: string, picture: string}} props
 */
export function PromoBanner({ tone, title, text, to, linkText, picture }) {
  return (
    <div className={`promo promo-${tone}`}>
      <div>
        <h2>{title}</h2>
        <p>{text}</p>
        <Button as={Link} to={to}>
          {linkText} <Icon name="arrow" />
        </Button>
      </div>
      <ProductPicture category={picture} />
    </div>
  );
}
