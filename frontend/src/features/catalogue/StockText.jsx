/** @param {{stock: Map<number, number> | undefined, productId: number}} props */
export function StockText({ stock, productId }) {
  if (!stock) {
    return <p className="stock">&nbsp;</p>; // not known. Do not guess
  }
  const available = stock.get(productId) ?? 0;
  if (available === 0) {
    return <p className="stock stock-out">Out of stock</p>;
  }
  return <p className="stock">{available < 5 ? `Only ${available} left` : "In stock"}</p>;
}
