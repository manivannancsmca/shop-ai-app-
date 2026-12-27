/** Which products of the wishlist the customer can buy now. Without an answer about the stock, try all. */
export function canBeMoved(item, stock) {
  return item.canBeBought && (!stock || stock.get(item.productId) > 0);
}

/**
 * What the customer reads after "Move all to cart".
 * @param {number} moved how many products went to the cart
 * @param {number} left how many are still on the wishlist
 * @param {boolean} isCartFull
 */
export function movedText(moved, left, isCartFull) {
  const sentences = [];
  if (moved > 0) {
    sentences.push(moved === 1 ? "1 product is in your cart now." : `${moved} products are in your cart now.`);
  }
  if (isCartFull) {
    sentences.push("Your cart is full: it can have 10 different products.");
  }
  if (left > 0) {
    sentences.push(left === 1 ? "1 product stays on your wishlist." : `${left} products stay on your wishlist.`);
  }
  return sentences.join(" ");
}
