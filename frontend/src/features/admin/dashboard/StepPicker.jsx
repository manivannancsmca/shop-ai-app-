import { STEP_TITLES } from "./reportMath.js";

/** Daily, weekly or monthly. */
export function StepPicker({ step, onChange }) {
  return (
    <select aria-label="Show the sales" value={step} onChange={(event) => onChange(event.target.value)}>
      {Object.entries(STEP_TITLES).map(([value, title]) => (
        <option key={value} value={value}>
          {title}
        </option>
      ))}
    </select>
  );
}
