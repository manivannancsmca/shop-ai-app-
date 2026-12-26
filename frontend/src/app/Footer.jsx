import { Link } from "react-router";
import { MAIN_CATEGORIES, categoryLink } from "../features/catalogue/categories.js";
import { Logo } from "../shop/Logo.jsx";

const SHOP_LINKS = [
  ...MAIN_CATEGORIES.map((category) => ({ to: categoryLink(category), text: category })),
  { to: "/categories", text: "All categories" },
];
const ACCOUNT_LINKS = [
  { to: "/account", text: "Account" },
  { to: "/orders", text: "Orders" },
  { to: "/wishlist", text: "Wishlist" },
  { to: "/cart", text: "Cart" },
];
const HELP_LINKS = [
  { to: "/help", text: "Delivery, returns, warranty and payment" },
  { to: "/assistant", text: "Ask Kadai" },
  { to: "/support", text: "Ask our team" },
];

export function Footer() {
  return (
    <footer className="footer">
      <div className="bar footer-columns">
        <div className="footer-about">
          <Logo />
          <p>Fresh groceries for your home. We show live prices and stock.</p>
        </div>
        <FooterLinks title="Shop" links={SHOP_LINKS} />
        <FooterLinks title="Your account" links={ACCOUNT_LINKS} />
        <FooterLinks title="Help" links={HELP_LINKS} />
      </div>
      <div className="footer-bottom">
        <div className="bar">
          <p>Kadai is a sample brand. Replace it with yours.</p>
        </div>
      </div>
    </footer>
  );
}

function FooterLinks({ title, links }) {
  return (
    <nav aria-label={title}>
      <h2>{title}</h2>
      <ul>
        {links.map(({ to, text }) => (
          <li key={to}>
            <Link to={to}>{text}</Link>
          </li>
        ))}
      </ul>
    </nav>
  );
}
