import { NavLink, useLocation } from "react-router";
import { formatNumber } from "../../../shared/formatters.js";
import { useAdminList } from "../adminHooks.js";
import { useChosenInView } from "../useChosenInView.js";

/**
 * The frame of all pages of "AI safety": the menu at the top, the list, and a box with the most important numbers.
 * On a big screen the page is as high as the window, and only the list scrolls.
 * @param {{title: string, side?: any, above?: any, children: any}} props side: next to the list. above: a line above the list
 */
export function SafetyPage({ title, side, above, children }) {
  return (
    <div className="safety">
      <title>{`${title} | Kadai admin`}</title>
      <div className="ai-head">
        <h1>AI safety</h1>
        <SafetyMenu />
      </div>
      {above}
      <div className={side ? "safety-layout with-side" : "safety-layout"}>
        {side && <aside className="safety-side">{side}</aside>}
        <div className="safety-main">{children}</div>
      </div>
    </div>
  );
}

function SafetyMenu() {
  const row = useChosenInView(useLocation().pathname);
  // The bell asks for the same flagged answers, so this is no extra call
  const { data: flagged } = useAdminList("/api/admin/ai/flagged-answers", "checked=false&size=1");
  const { data: picked } = useAdminList("/api/admin/ai/picked-answers", "size=1");
  return (
    <nav className="segments" aria-label="AI safety" ref={row}>
      <NavLink to="/admin/ai-safety" end>
        Flagged answers <Waiting list={flagged} />
      </NavLink>
      <NavLink to="/admin/ai-safety/random">
        Random check <Waiting list={picked} />
      </NavLink>
      <NavLink to="/admin/ai-safety/blocks">Blocked by our checks</NavLink>
      <NavLink to="/admin/ai-safety/tools">What the AI did</NavLink>
      <NavLink to="/admin/ai-safety/tests">Quality tests</NavLink>
    </nav>
  );
}

function Waiting({ list }) {
  if (!list?.total) {
    return null;
  }
  return (
    <span className="menu-count">
      {formatNumber(list.total)}
      {list.hasMore && "+"}
      <span className="visually-hidden"> to check</span>
    </span>
  );
}
