import { Link } from "react-router";
import { GroceryBag } from "../../shared/GroceryBag.jsx";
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
