import { Link, Navigate, NavLink, Outlet, ScrollRestoration, useLocation, useNavigate, useSearchParams } from "react-router";
import { useAuth } from "../features/auth/AuthProvider.jsx";
import { useCart } from "../features/cart/cartHooks.js";
import { CATEGORIES } from "../features/catalogue/categories.js";

/** The top and bottom of every page. <Outlet /> is the page itself. */
export function Layout() {
  const { isAdmin } = useAuth();
  const location = useLocation();

  // An admin cannot shop, so we always show the admin area
  if (isAdmin) {
    const from = location.state?.from ?? "";
    return <Navigate to={from.startsWith("/admin") ? from : "/admin"} replace />;
  }
  return (
    <>
      <a className="skip-link" href="#content">
        Skip to content
      </a>
      <Header />
      <main id="content" className="page" tabIndex={-1}>
        <Outlet />
      </main>
      <footer className="footer">
        <Link to="/help">Help: delivery, returns, warranty and payment</Link>
        <p>Kadai is a sample brand. Replace it with yours.</p>
      </footer>
      <ScrollRestoration />
    </>
  );
}

function Header() {
  const { isSignedIn } = useAuth();
  const { data: cart } = useCart();
  const count = cart ? cart.items.reduce((sum, item) => sum + item.quantity, 0) : 0;

  return (
    <header className="header">
      <div className="header-top">
        <Link className="logo" to="/">
          Kadai
        </Link>
        <SearchBox />
        <nav className="header-links" aria-label="Your shop">
          <NavLink className="ask-link" to="/assistant">
            Ask Kadai
          </NavLink>
          <NavLink to="/orders">Orders</NavLink>
          <NavLink to="/wishlist">Wishlist</NavLink>
          {isSignedIn ? <NavLink to="/account">Account</NavLink> : <NavLink to="/sign-in">Sign in</NavLink>}
          <NavLink to="/cart">Cart ({count})</NavLink>
        </nav>
      </div>
      <nav className="categories" aria-label="Categories">
        {CATEGORIES.map((category) => (
          <Link key={category} to={`/search?category=${encodeURIComponent(category)}`}>
            {category}
          </Link>
        ))}
      </nav>
    </header>
  );
}

function SearchBox() {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const text = params.get("q") ?? "";

  function search(event) {
    event.preventDefault();
    const q = new FormData(event.target).get("q");
    navigate(`/search?q=${encodeURIComponent(q)}`);
  }

  // "key" makes a new input when the address changes, so it always shows the current search
  return (
    <form className="search-box" role="search" onSubmit={search}>
      <input key={text} name="q" type="search" defaultValue={text} aria-label="Search products"
        placeholder="Search by name or model number" />
      <button className="button">Search</button>
    </form>
  );
}
