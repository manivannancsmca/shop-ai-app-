const PATHS = {
  alert: "M12 8v5M12 16.5v.01M12 3a9 9 0 1 1 0 18a9 9 0 0 1 0-18",
  ad: "M4 10v4h3l8 4V6L7 10zM18.5 9.5a4 4 0 0 1 0 5M8 14.5l1 4.5h2.5l-1-3.5",
  arrow: "M5 12h14M13 6l6 6-6 6",
  bell: "M6 16.5V11a6 6 0 0 1 12 0v5.5l1.5 1.5h-15zM10 20.5h4",
  box: "M4 8l8-4 8 4v8l-8 4-8-4zM4 8l8 4 8-4M12 12v8",
  calendar: "M4 6h16v14H4zM4 10.5h16M8.5 3.5V8M15.5 3.5V8",
  card: "M3 6h18v12H3zM3 10h18M7 15h4",
  cart: "M3 4h2.5l2.2 11h10.6L20.5 7H6.2M9 19.5v.01M17 19.5v.01",
  chart: "M4 20h16M7 20v-7M12 20V5M17 20v-10",
  chat: "M4 5h16v11H11l-4 4v-4H4zM8.5 10.5v.01M12 10.5v.01M15.5 10.5v.01",
  check: "M5 12.5l4.5 4.5L19 7.5",
  close: "M6.5 6.5l11 11M17.5 6.5l-11 11",
  copy: "M9 9h11v11H9zM5.5 15H4V4h11v1.5",
  coupon: "M4 7h16v3.5a1.7 1.7 0 0 0 0 3V17H4v-3.5a1.7 1.7 0 0 0 0-3zM9.5 14.5l5-5M9.7 9.8v.01M14.3 14.2v.01",
  document: "M6 3h8l4 4v14H6zM14 3v4h4M9 12h6M9 16h6",
  down: "M6 9.5l6 6 6-6",
  download: "M12 4v11M7.5 11l4.5 4.5 4.5-4.5M4.5 20h15",
  eye: "M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12M12 9.3a2.7 2.7 0 1 1 0 5.4a2.7 2.7 0 0 1 0-5.4",
  filter: "M4 7h16M7 12h10M10 17h4",
  heart: "M12 20s-8-4.7-8-10.5A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 8 2.5C20 15.3 12 20 12 20z",
  home: "M4 11l8-7 8 7M6 9.5V20h4.5v-5.5h3V20H18V9.5",
  lock: "M6 10.5h12V20H6zM8.5 10.5V7.5a3.5 3.5 0 0 1 7 0v3M12 14.5v1.5",
  mail: "M3 5.5h18v13H3zM3.5 6.5L12 13l8.5-6.5",
  menu: "M4 6h16M4 12h16M4 18h16",
  microphone: "M12 3a3 3 0 0 1 3 3v5a3 3 0 0 1-6 0V6a3 3 0 0 1 3-3M5.5 11a6.5 6.5 0 0 0 13 0M12 17.5V21M8.5 21h7",
  people: "M9 5a3.5 3.5 0 1 1 0 7a3.5 3.5 0 0 1 0-7M2.5 19.5c0-3.5 2.7-5 6.5-5s6.5 1.5 6.5 5M16 5.3a3.3 3.3 0 0 1 0 6.4M18 14.8c2.2.6 3.5 2.1 3.5 4.7",
  question: "M12 3a9 9 0 1 1 0 18a9 9 0 0 1 0-18M9.3 9.5a2.8 2.8 0 1 1 4 2.6c-.8.4-1.3 1-1.3 1.9M12 16.8v.01",
  repeat: "M5 11a7 7 0 0 1 12.5-4L20 9.5M20 4.5v5h-5M19 13a7 7 0 0 1-12.5 4L4 14.5M4 19.5v-5h5",
  return: "M9 5L4 10l5 5M4 10h10a5 5 0 0 1 0 10h-3",
  rupee: "M7 5h10M7 9.5h10M7 5h3a4.5 4.5 0 0 1 0 9H7l7 6.5",
  search: "M10.5 4a6.5 6.5 0 1 1 0 13a6.5 6.5 0 0 1 0-13M15.5 15.5L20 20",
  shelf: "M4 3v18M20 3v18M4 10.5h16M4 18.5h16M7 10.5V6h5v4.5M12 18.5V14h5v4.5",
  shield: "M12 3l8 3v5.5c0 4.7-3.2 8-8 9.5-4.8-1.5-8-4.8-8-9.5V6zM8.5 12l2.5 2.5 4.5-5",
  signOut: "M14 4H5v16h9M10 12h10.5M17 8.5l3.5 3.5-3.5 3.5",
  stop: "M6 6h12v12H6z",
  star: "M12 3.5l2.6 5.4 5.9.8-4.3 4.1 1 5.9-5.2-2.8-5.2 2.8 1-5.9L3.5 9.7l5.9-.8z",
  // The lid is an own path, so it can open (see .delete-button)
  trash: ["M4.5 6.5h15M9.5 6.5V4h5v2.5", "M6.5 6.5l.9 13.5h9.2l.9-13.5M10.2 10.5v5.5M13.8 10.5v5.5"],
  truck: "M3 6h11v11H3zM14 10h4l3 3v4h-7M7 19.5v.01M17.5 19.5v.01",
  up: "M12 19V5M6 11l6-6 6 6",
  user: "M12 4a4 4 0 1 1 0 8a4 4 0 0 1 0-8M4.5 20c0-4 3.3-6 7.5-6s7.5 2 7.5 6",
};

/** A line drawing in the colour of the text. A screen reader skips it, so there must be a text next to it. */
export function Icon({ name }) {
  return (
    <svg className="icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round"
      strokeLinejoin="round" aria-hidden="true">
      {[PATHS[name]].flat().map((path) => (
        <path key={path} d={path} />
      ))}
    </svg>
  );
}
