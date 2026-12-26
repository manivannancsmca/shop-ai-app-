import { GroceryBag } from "../../shared/GroceryBag.jsx";
import { ProductPicture } from "../../shared/ProductPicture.jsx";

// Food that is not in the bag. The drawings and colours are the same as on the product cards. The colours are in tokens.css
const TILES = [
  { name: "yogurt", color: "sky" },
  { name: "egg", color: "leaf" },
  { name: "cheese", color: "berry" },
  { name: "bread", color: "orange" },
];

/** The box of the pages for signing in, registering and passwords. "children" is the form. */
export function AuthForm({ onSubmit, children }) {
  return (
    <div className="auth">
      <div className="auth-wall">
        <div className="auth-bag">
          <GroceryBag />
        </div>
        {TILES.map(({ name, color }) => (
          <div key={name} className="auth-tile" style={{ background: `var(--${color}-light)` }}>
            <ProductPicture name={name} />
          </div>
        ))}
        <div className="auth-text">
          <h2>Good food starts here</h2>
          <p>One account for your orders, your wishlist and Ask Kadai.</p>
        </div>
      </div>
      <form className="small-form" onSubmit={onSubmit}>
        {children}
      </form>
    </div>
  );
}
