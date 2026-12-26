/** One line with a bar, for example "Helpful 12". @param {{title: string, text: string, percent: number}} props */
export function CountBar({ title, text, percent }) {
  return (
    <span className="count-bar">
      <span>{title}</span>
      <strong>{text}</strong>
      <span className="bar-line">
        <span style={{ width: `${percent}%` }} />
      </span>
    </span>
  );
}
