import { Icon } from "./Icon.jsx";

/**
 * The one look for deleting and removing, in the shop and the admin area.
 * With a text: <DeleteButton>Remove photo</DeleteButton>
 * Only the icon, for a line of a list: <DeleteButton label="Remove Apples" />. The label is for screen readers.
 * Other properties (disabled, onClick, ...) go to the button. A cross (icon "close") is only for closing and clearing.
 */
export function DeleteButton({ label, className, children, ...props }) {
  const classes = ["delete-button", children && "with-text", className].filter(Boolean).join(" ");
  return (
    <button type="button" className={classes} aria-label={label} title={children ? undefined : "Remove"}
      {...props}>
      <Icon name="trash" />
      {children}
    </button>
  );
}
