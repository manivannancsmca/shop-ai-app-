const PATHS = {
  alert: "M12 8v5M12 16.5v.01M12 3a9 9 0 1 1 0 18a9 9 0 0 1 0-18",
  arrow: "M5 12h14M13 6l6 6-6 6",
  box: "M4 8l8-4 8 4v8l-8 4-8-4zM4 8l8 4 8-4M12 12v8",
  card: "M3 6h18v12H3zM3 10h18M7 15h4",
  cart: "M3 4h2.5l2.2 11h10.6L20.5 7H6.2M9 19.5v.01M17 19.5v.01",
  chat: "M4 5h16v11H11l-4 4v-4H4zM8.5 10.5v.01M12 10.5v.01M15.5 10.5v.01",
  document: "M6 3h8l4 4v14H6zM14 3v4h4M9 12h6M9 16h6",
  filter: "M4 7h16M7 12h10M10 17h4",
  heart: "M12 20s-8-4.7-8-10.5A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 8 2.5C20 15.3 12 20 12 20z",
  menu: "M4 6h16M4 12h16M4 18h16",
  return: "M9 5L4 10l5 5M4 10h10a5 5 0 0 1 0 10h-3",
  search: "M10.5 4a6.5 6.5 0 1 1 0 13a6.5 6.5 0 0 1 0-13M15.5 15.5L20 20",
  truck: "M3 6h11v11H3zM14 10h4l3 3v4h-7M7 19.5v.01M17.5 19.5v.01",
  user: "M12 4a4 4 0 1 1 0 8a4 4 0 0 1 0-8M4.5 20c0-4 3.3-6 7.5-6s7.5 2 7.5 6",
};

/** A line drawing in the colour of the text. A screen reader skips it, so there must be a text next to it. */
export function Icon({ name }) {
  return (
    <svg className="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round"
      strokeLinejoin="round" aria-hidden="true">
      <path d={PATHS[name]} />
    </svg>
  );
}
