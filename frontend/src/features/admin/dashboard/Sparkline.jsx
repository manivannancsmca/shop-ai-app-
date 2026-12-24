const WIDTH = 100;
const HEIGHT = 30;

/** A small line without numbers. It shows only if the days go up or down. */
export function Sparkline({ values }) {
  const highest = Math.max(...values, 1);
  if (values.length < 2) {
    return null;
  }
  const points = values.map((value, index) => {
    const x = (index / (values.length - 1)) * WIDTH;
    const y = HEIGHT - (value / highest) * HEIGHT; // in SVG, 0 is at the top
    return `${x.toFixed(1)},${y.toFixed(1)}`;
  });
  return (
    <svg className="sparkline" viewBox={`0 -2 ${WIDTH} ${HEIGHT + 4}`} preserveAspectRatio="none" aria-hidden="true">
      <polygon points={`0,${HEIGHT} ${points.join(" ")} ${WIDTH},${HEIGHT}`} />
      <polyline points={points.join(" ")} />
    </svg>
  );
}
