import { Icon } from "./Icon.jsx";

/**
 * Looks the same as a button and as a link: <Button as={Link} to="/cart">.
 * Other properties (type, disabled, onClick, ...) go to the element.
 * @param {{variant?: "white" | "red" | "delete", size?: "small", icon?: string}} props
 */
export function Button({ as: Element = "button", variant, size, icon, children, ...props }) {
  const classes = ["button", variant && `button-${variant}`, size && `button-${size}`].filter(Boolean).join(" ");
  return (
    <Element className={classes} {...props}>
      {icon && <Icon name={icon} />}
      {children}
    </Element>
  );
}
