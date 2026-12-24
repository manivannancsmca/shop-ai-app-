import { Link } from "react-router";
import { ProductPicture } from "../shared/ProductPicture.jsx";
import { Button } from "./Button.jsx";
import { Icon } from "./Icon.jsx";

/** @param {{tone: "green" | "orange" | "peach", title: string, text: string, to: string, linkText: string, category: string, pictureId: number}} props */
export function PromoBanner({ tone, title, text, to, linkText, category, pictureId }) {
  return (
    <div className={`promo promo-${tone}`}>
      <div>
        <h2>{title}</h2>
        <p>{text}</p>
        <Button as={Link} to={to}>
          {linkText} <Icon name="arrow" />
        </Button>
      </div>
      <ProductPicture category={category} id={pictureId} />
    </div>
  );
}
