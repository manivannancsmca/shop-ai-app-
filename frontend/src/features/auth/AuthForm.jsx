import { GroceryBag } from "../../shared/GroceryBag.jsx";
import { ProductPicture } from "../../shared/ProductPicture.jsx";
import { Icon } from "../../shop/Icon.jsx";

// Food that is not in the bag. The drawings and colours are the same as on the product cards. The colours are in tokens.css
const TILES = [
  { name: "yogurt", color: "sky" },
  { name: "egg", color: "leaf" },
  { name: "cheese", color: "berry" },
  { name: "bread", color: "orange" },
];

/**
 * The box of the pages for signing in, registering and passwords. "children" is the form.
 * picture, title, text and reasons are for the side with the food tiles.
 */
export function AuthForm({ picture = <GroceryBag />, title, text, reasons = [], onSubmit, children }) {
  return (
    <div className="auth">
      <div className="auth-wall">
        <div className="auth-picture">{picture}</div>
        {TILES.map(({ name, color }) => (
          <div key={name} className="auth-tile" style={{ background: `var(--${color}-light)` }}>
            <ProductPicture name={name} />
          </div>
        ))}
        <div className="auth-text">
          <h2>{title}</h2>
          {text && <p>{text}</p>}
          {reasons.length > 0 && (
            <ul>
              {reasons.map((reason) => (
                <li key={reason.icon}>
                  <Icon name={reason.icon} /> {reason.text}
                </li>
              ))}
            </ul>
          )}
        </div>
      </div>
      <form className="small-form" onSubmit={onSubmit}>
        {children}
      </form>
    </div>
  );
}
