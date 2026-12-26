import { Link } from "react-router";
import { Button } from "../shop/Button.jsx";
import { ErrorCard, Fruit404 } from "./ErrorCard.jsx";

const LINKS = [
  { to: "/search", icon: "search", title: "All products", text: "Search and filter" },
  { to: "/orders", icon: "box", title: "Your orders", text: "Track, pay or return" },
  { to: "/cart", icon: "cart", title: "Your cart", text: "What you want to buy" },
  { to: "/help", icon: "question", title: "Help", text: "Delivery, returns, payment" },
];

/** The admin area shows this page to a customer, without our Layout. So it needs its own "shop". */
export function NotFoundPage() {
  return (
    <div className="shop not-found">
      <title>Not found | Kadai</title>
      <ErrorCard title="We cannot find this page" text="Maybe the address is wrong, or the page is gone."
        picture={<Fruit404 />} links={LINKS} as={Link}>
        <Button as={Link} to="/" icon="home">
          Go to the start page
        </Button>
      </ErrorCard>
    </div>
  );
}
