const FOOD = ["Eggs", "Cheese", "Bread"];

/** A decoration for the password pages: a shopping list where only the password is still open. */
export function ShoppingNote() {
  return (
    <svg viewBox="0 0 400 300" aria-hidden="true">
      <g transform="rotate(-4 200 150)">
        <rect x="104" y="26" width="200" height="256" rx="8" fill="#ecd27a" />
        <rect x="96" y="18" width="200" height="256" rx="8" fill="#ffffff" />
        <rect x="160" y="6" width="72" height="24" rx="3" fill="#4ea63f" />
        <text x="118" y="68" fill="#14602a" fontSize="23" fontWeight="800">
          Shopping list
        </text>
        {FOOD.map((name, index) => (
          <Line key={name} name={name} y={106 + index * 44} isDone />
        ))}
        <Line name="Password" y={238} />
      </g>
    </svg>
  );
}

function Line({ name, y, isDone }) {
  return (
    <>
      <rect x="118" y={y - 18} width="24" height="24" rx="6" fill={isDone ? "#4ea63f" : "#ffe0cc"}
        stroke={isDone ? "#4ea63f" : "#ea5e11"} strokeWidth="2.5" />
      {isDone && (
        <path d={`M124 ${y - 6} l5 5 l8 -9`} fill="none" stroke="#ffffff" strokeWidth="3.5" strokeLinecap="round"
          strokeLinejoin="round" />
      )}
      <text x="154" y={y + 1} fill={isDone ? "#55635c" : "#0d1f17"} fontSize="20" fontWeight={isDone ? 500 : 800}>
        {name}
      </text>
    </>
  );
}
