import { Badge } from "./Badge.jsx";

export function StockLevel({ available }) {
  if (available === 0) return <Badge tone="error">Out of stock</Badge>;
  // The same number as LOW_STOCK in StockService.java
  if (available < 5) return <Badge tone="warning">Low</Badge>;
  return <Badge tone="success">In stock</Badge>;
}
