import { Link } from "react-router";
import { Small } from "../../shared/productDrawings.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { categoryLink } from "./categories.js";

/** The big banner at the top of the start page. */
export function Hero() {
  return (
    <section className="hero">
      <div>
        <h1>Freshness delivered to you</h1>
        <p>Groceries for a healthier, happier home.</p>
        <Button as={Link} to={categoryLink("Fruits & Vegetables")}>
          Shop fresh now <Icon name="arrow" />
        </Button>
        <ul className="hero-points">
          <li>
            <Icon name="truck" /> Free delivery
          </li>
          <li>
            <Icon name="box" /> Live stock
          </li>
          <li>
            <Icon name="chat" /> Help from Ask Kadai
          </li>
        </ul>
      </div>
      <div className="hero-picture">
        <GroceryBag />
        <p className="hero-badge">
          <span>Free</span>
          <strong>delivery</strong>
        </p>
      </div>
    </section>
  );
}

/** What comes first in the code is behind. So first the food, and then the bag in front of it. */
function GroceryBag() {
  return (
    <svg viewBox="0 0 400 300" aria-hidden="true">
      <Small name="broccoli" x={134} y={76} size={1} />
      <Small name="milk" x={200} y={72} size={1} />
      <Small name="carrot" x={262} y={82} size={1} />
      <Small name="tomato" x={158} y={118} size={0.7} />
      <Small name="apple" x={232} y={120} size={0.6} />

      <path d="M108 128 H284 L294 286 H98 z" fill="#d9ad77" />
      <path d="M284 128 L294 286 H262 L256 128 z" fill="#c49560" />
      <path d="M108 128 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 v14 H107 z" fill="#c49560" />
      <text x="180" y="212" fill="#14602a" fontSize="34" fontWeight="800" textAnchor="middle">
        Kadai
      </text>
      <text x="180" y="234" fill="#14602a" fontSize="13" fontWeight="600" textAnchor="middle">
        Good food. Happier you.
      </text>

      <Small name="orange" x={76} y={246} size={0.72} />
      <Small name="banana" x={318} y={244} size={0.9} />
    </svg>
  );
}
