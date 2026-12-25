import { NavLink } from "react-router";

/** The title and the three parts of "AI safety". */
export function SafetyMenu() {
  return (
    <>
      <h1>AI safety</h1>
      <nav className="sub-menu" aria-label="AI safety">
        <NavLink to="/admin/ai-safety" end>
          Flagged answers
        </NavLink>
        <NavLink to="/admin/ai-safety/blocks">Blocked by our checks</NavLink>
        <NavLink to="/admin/ai-safety/tests">Quality tests</NavLink>
      </nav>
    </>
  );
}
