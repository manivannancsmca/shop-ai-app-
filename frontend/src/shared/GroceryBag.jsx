import { Small } from "./productDrawings.jsx";

/** Our bag, full of food. What comes first in the code is behind. So first the food, and then the bag in front of it. */
export function GroceryBag() {
  return (
    <svg viewBox="0 0 400 300" aria-hidden="true">
      <Small name="broccoli" x={134} y={76} size={1} />
      <Small name="milk" x={200} y={72} size={1} />
      <Small name="carrot" x={262} y={82} size={1} />
      <Small name="tomato" x={158} y={118} size={0.7} />
      <Small name="apple" x={232} y={120} size={0.6} />

      <path d="M108 128 H284 L294 286 H98 z" fill="#d9ad77" />
      <path d="M284 128 L294 286 H262 L256 128 z" fill="#c49560" />
      <path d="M108 128 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 l11 9 l11 -9 v14 H107 z" fill="#c49560" />
      <text x="180" y="212" fill="#14602a" fontSize="34" fontWeight="800" textAnchor="middle">
        Kadai
      </text>
      <text x="180" y="234" fill="#14602a" fontSize="13" fontWeight="600" textAnchor="middle">
        Good food. Happier you.
      </text>

      <Small name="orange" x={76} y={246} size={0.72} />
      <Small name="banana" x={318} y={244} size={0.9} />
    </svg>
  );
}
