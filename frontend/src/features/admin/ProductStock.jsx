/** Two cells of a table. A draft has no stock yet, so there is no item. */
export function ProductStock({ item }) {
  if (!item) {
    return (
      <>
        <td className="number">-</td>
        <td className="number">-</td>
      </>
    );
  }
  // The same number as LOW_STOCK in StockService.java
  const isLow = item.available < 5;
  return (
    <>
      <td className={isLow ? "number low" : "number"}>
        {item.available}
        {isLow && <span className="quiet"> low</span>}
      </td>
      <td className="number">{item.reserved}</td>
    </>
  );
}
