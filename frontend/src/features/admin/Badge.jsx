/** A small coloured text for a status. @param {{tone?: "success" | "warning" | "error"}} props without tone it is grey */
export function Badge({ tone, children }) {
  return <span className={tone ? `badge badge-${tone}` : "badge"}>{children}</span>;
}
