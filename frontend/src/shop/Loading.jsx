const SHAPES = { products: Products, product: Product, lines: Lines, table: Table, report: Report, text: Text };

/**
 * Grey shapes in the place of the data that is still loading. They look like the real content, so the page does not jump.
 * Without a shape, the leaves of the logo grow (see .leaf-loader in index.html).
 * @param {{shape?: "products" | "product" | "lines" | "table" | "report" | "text", count?: number}} props
 *   count: how many products, lines or rows
 */
export function Loading({ shape, count }) {
  const Shape = SHAPES[shape];
  return (
    <div className={Shape ? "loading loading-shape" : "loading"} role="status">
      <span className="visually-hidden">Loading...</span>
      <div aria-hidden="true">{Shape ? <Shape count={count} /> : <Leaves />}</div>
    </div>
  );
}

/** The same drawing as in Logo.jsx. */
function Leaves() {
  return (
    <svg className="leaf-loader" viewBox="0 0 40 40">
      <path d="M19 36C19 22 12 14 3 12c0 12 5 20 16 24z" />
      <path d="M21 36c0-16 5-26 16-30 1 15-4 26-16 30z" />
      <circle cx="17" cy="8" r="4" />
    </svg>
  );
}

/** One grey line in the place of a text. */
function Bone({ width, height }) {
  return <i className="bone" style={{ width, height }} />;
}

function repeat(count, render) {
  return Array.from({ length: count }, (_, index) => render(index));
}

/** The classes of ProductGrid and ProductCard, so the sizes are right on every page and screen. */
function Products({ count = 8 }) {
  return (
    <ul className="product-grid">
      {repeat(count, (index) => (
        <li key={index}>
          <div className="product-card">
            <div className="picture">
              <svg viewBox="0 0 200 150" />
            </div>
            <div className="product-card-text">
              <Bone width="80%" />
              <Bone width="35%" />
              <Bone width="55%" />
            </div>
            <div className="product-card-action">
              <Bone width="100%" height="1.75rem" />
            </div>
          </div>
        </li>
      ))}
    </ul>
  );
}

/** The top of ProductPage. */
function Product() {
  return (
    <div className="product-page">
      <Bone width="14rem" />
      <div className="product-stage">
        <div className="product-gallery">
          <div className="picture">
            <svg viewBox="0 0 200 150" />
          </div>
        </div>
        <div className="product-text">
          <Bone width="60%" height="2rem" />
          <Bone width="85%" />
          <Bone width="70%" />
        </div>
        <div className="buy-box">
          <Bone width="45%" height="1.75rem" />
          <Bone width="100%" height="2.75rem" />
          <Bone width="65%" />
          <Bone width="50%" />
        </div>
      </div>
    </div>
  );
}

/** A list with a picture, a title and a text on each line. */
function Lines({ count = 4 }) {
  return repeat(count, (index) => (
    <div key={index} className="bone-line">
      <Bone width="3rem" height="3rem" />
      <div>
        <Bone width={index % 2 ? "45%" : "35%"} />
        <Bone width={index % 2 ? "65%" : "80%"} />
      </div>
      <Bone width="4rem" />
    </div>
  ));
}

/** The rows of an admin list. The first one is the head. */
function Table({ count = 8 }) {
  return repeat(count + 1, (index) => (
    <div key={index} className="bone-row">
      <Bone width={index % 2 ? "70%" : "55%"} />
      <Bone width={index % 3 ? "60%" : "80%"} />
      <Bone width="50%" />
      <Bone width="65%" />
      <Bone width="4.5rem" height="1.2rem" />
    </div>
  ));
}

const BARS = [45, 70, 55, 85, 60, 95, 75, 50, 80, 65, 90, 70]; // the heights of the bars, in percent

/** Four numbers, and a chart below. */
function Report() {
  return (
    <>
      <ul className="ai-stats">
        {repeat(4, (index) => (
          <li key={index} className="card">
            <Bone width="50%" />
            <Bone width="75%" height="1.75rem" />
            <Bone width="40%" />
          </li>
        ))}
      </ul>
      <div className="card bone-chart">
        {BARS.map((height, index) => (
          <Bone key={index} height={`${height}%`} />
        ))}
      </div>
    </>
  );
}

function Text() {
  return (
    <div className="bone-text">
      <Bone width="40%" height="1.5rem" />
      <Bone width="95%" />
      <Bone width="88%" />
      <Bone width="60%" />
      <Bone width="30%" height="1.2rem" />
      <Bone width="92%" />
      <Bone width="75%" />
    </div>
  );
}
