import { useState } from "react";

const COLOURS = ["#2a9087", "#d9654a", "#3f6fb2", "#ffb43a", "#8b77b8", "#6b9a4b"];
const DARK = "#14211f";
const GREY = "#9fafab";

/** The photo of the product. Without a photo, or if it cannot be loaded, we draw a simple picture for the category. */
export function ProductPicture({ category, id = 0, photoId }) {
  const [brokenPhotoId, setBrokenPhotoId] = useState(null);

  if (photoId && photoId !== brokenPhotoId) {
    return (
      <div className="picture">
        {/* alt="": the product name is next to the picture, so a screen reader can skip it */}
        <img src={`/api/product-photos/${photoId}`} alt="" loading="lazy" onError={() => setBrokenPhotoId(photoId)} />
      </div>
    );
  }
  const colour = COLOURS[id % COLOURS.length];
  return (
    <div className="picture">
      {/* aria-hidden: the product name is next to the picture, so a screen reader can skip it */}
      <svg viewBox="0 0 200 150" aria-hidden="true">
        {draw(category, colour)}
      </svg>
    </div>
  );
}

function draw(category, colour) {
  switch (category) {
    case "Phones":
      return (
        <>
          <rect x="70" y="18" width="60" height="114" rx="9" fill={DARK} />
          <rect x="75" y="23" width="50" height="104" rx="5" fill={colour} />
        </>
      );
    case "Audio":
      return (
        <>
          <path d="M58 85 V75 a42 42 0 0 1 84 0 V85" fill="none" stroke={DARK} strokeWidth="9" />
          <rect x="45" y="78" width="28" height="42" rx="11" fill={colour} />
          <rect x="127" y="78" width="28" height="42" rx="11" fill={colour} />
        </>
      );
    case "Monitors":
      return (
        <>
          <rect x="35" y="24" width="130" height="78" rx="4" fill={DARK} />
          <rect x="40" y="29" width="120" height="65" fill={colour} />
          <path d="M92 102 h16 l3 18 h-22 z" fill={GREY} />
          <rect x="73" y="118" width="54" height="6" rx="3" fill={GREY} />
        </>
      );
    case "Keyboards and mice":
      return (
        <>
          <rect x="76" y="28" width="48" height="90" rx="24" fill={colour} />
          <path d="M76 64 h48 M100 28 v36" stroke={DARK} strokeWidth="3" />
          <rect x="96" y="40" width="8" height="16" rx="4" fill={DARK} />
        </>
      );
    case "Chargers and hubs":
      return (
        <>
          <path d="M55 62 h16 M55 86 h16" stroke={GREY} strokeWidth="6" />
          <rect x="70" y="44" width="58" height="60" rx="9" fill="white" stroke={DARK} strokeWidth="4" />
          <path d="M128 74 h16 a20 20 0 0 1 0 42 h-22" fill="none" stroke={colour} strokeWidth="6" strokeLinecap="round" />
        </>
      );
    default: // Laptops
      return (
        <>
          <rect x="47" y="28" width="106" height="70" rx="6" fill={DARK} />
          <rect x="53" y="34" width="94" height="58" rx="2" fill={colour} />
          <path d="M32 100 h136 l-7 11 q-1 2 -4 2 h-114 q-3 0 -4 -2 z" fill={GREY} />
        </>
      );
  }
}
