import { useNavigate } from "react-router";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { Button } from "../../shop/Button.jsx";
import { Icon } from "../../shop/Icon.jsx";

/** The big banner at the top of the start page. */
export function Hero() {
  const navigate = useNavigate();

  function search(event) {
    event.preventDefault();
    navigate(`/search?q=${encodeURIComponent(new FormData(event.target).get("q"))}`);
  }

  return (
    <section className="hero">
      <div>
        <h1>Say what you need. Get the right gadget.</h1>
        <p>Laptops, phones, audio and more. We show live prices and stock.</p>
        <form className="search-box" onSubmit={search}>
          <input name="q" aria-label="What do you need?" placeholder="Light laptop for college" required />
          <Button>
            Search <Icon name="arrow" />
          </Button>
        </form>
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
      <div className="hero-pictures">
        <ProductPicture category="Laptops" id={5} />
        <ProductPicture category="Phones" id={1} />
        <p className="hero-badge">
          <span>Free</span>
          <strong>delivery</strong>
        </p>
      </div>
    </section>
  );
}
