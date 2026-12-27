/**
 * Which products of an old order we put into the cart, and what we must tell the customer.
 * If a product is already in the cart, the larger quantity stays. So a second click changes nothing.
 * @param {{ productId: number, name: string, quantity: number }[]} orderItems
 * @param {{ productId: number, quantity: number }[]} cartItems
 * @param {Map<number, number> | null} stock product id -> how many can be bought. null: we do not know it
 * @returns {{ toSave: { productId: number, name: string, quantity: number }[], notes: string[] }}
 */
export function planCart(orderItems, cartItems, stock) {
  const toSave = [];
  const notes = [];
  for (const { productId, name, quantity } of orderItems) {
    // Without the stock, try all. The shop checks it again when the customer orders
    const available = stock ? (stock.get(productId) ?? 0) : quantity;
    if (available === 0) {
      notes.push(`${name} is not available now.`);
      continue;
    }
    if (available < quantity) {
      notes.push(`${name}: we have only ${available}, and not ${quantity}.`);
    }
    const newQuantity = Math.min(quantity, available);
    const inCart = cartItems.find((item) => item.productId === productId)?.quantity ?? 0;
    if (newQuantity > inCart) {
      toSave.push({ productId, name, quantity: newQuantity });
    }
  }
  return { toSave, notes };
}
