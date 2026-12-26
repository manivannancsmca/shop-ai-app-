import { Link, NavLink, useLocation, useSearchParams } from "react-router";
import { useAuth } from "../features/auth/AuthProvider.jsx";
import { useCart } from "../features/cart/cartHooks.js";
import { MAIN_CATEGORIES, categoryLink } from "../features/catalogue/categories.js";
import { Icon } from "../shop/Icon.jsx";
import { Logo } from "../shop/Logo.jsx";
import { SearchBox } from "./SearchBox.jsx";

export function Header() {
  return (
    <>
      <div className="topbar">
        <div className="bar">
          <p>Free delivery on every order</p>
          <nav aria-label="Service">
            <Link to="/help">Help</Link>
          </nav>
        </div>
      </div>
      <header className="header">
        <div className="bar header-main">
          <Logo />
          <SearchBox />
          <ShopLinks />
        </div>
        <CategoryBar />
      </header>
    </>
  );
}

function ShopLinks() {
  const { isSignedIn } = useAuth();
  const { data: cart } = useCart();
  const count = cart ? cart.items.reduce((sum, item) => sum + item.quantity, 0) : 0;

  return (
    <nav className="header-links" aria-label="Your shop">
      <IconLink to="/orders" icon="box" text="Orders" />
      <IconLink to="/wishlist" icon="heart" text="Wishlist" />
      {isSignedIn ? (
        <IconLink to="/account" icon="user" text="Account" />
      ) : (
        <IconLink to="/sign-in" icon="user" text="Sign in" />
      )}
      <NavLink to="/cart" aria-label={`Cart (${count})`}>
        <Icon name="cart" />
        <span className="label">Cart</span>
        {count > 0 && <span className="cart-count">{count}</span>}
      </NavLink>
    </nav>
  );
}

function IconLink({ to, icon, text }) {
  return (
    <NavLink to={to}>
      <Icon name={icon} />
      <span className="label">{text}</span>
    </NavLink>
  );
}

function CategoryBar() {
  const { pathname } = useLocation();
  const [params] = useSearchParams();
  const isSearch = pathname === "/search";
  const current = isSearch ? params.get("category") : null;
  const isAll = isSearch && !current && !params.get("q");

  return (
    <nav className="category-bar" aria-label="Categories">
      <div className="bar">
        <Link to="/search" aria-current={isAll ? "page" : undefined}>
          <Icon name="menu" /> All products
        </Link>
        {MAIN_CATEGORIES.map((category) => (
          <Link key={category} to={categoryLink(category)} aria-current={category === current ? "page" : undefined}>
            {category}
          </Link>
        ))}
        <NavLink to="/categories">More</NavLink>
        <NavLink className="ask-link" to="/assistant">
          <Icon name="chat" /> Ask Kadai
        </NavLink>
      </div>
    </nav>
  );
}
