import { useEffect, useState } from "react";

/** The value, but only after it did not change for 200 milliseconds. So we do not ask the server for every letter. */
export function useDelayed(value) {
  const [delayed, setDelayed] = useState(value);
  useEffect(() => {
    const timer = setTimeout(() => setDelayed(value), 200);
    return () => clearTimeout(timer);
  }, [value]);
  return delayed;
}
