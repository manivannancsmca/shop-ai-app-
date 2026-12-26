import { Link, useLocation, useNavigate } from "react-router";
import { SidePanel } from "./SidePanel.jsx";

/**
 * A side panel with its own address, over the page of a list. So other pages can link to it.
 * @param {{label: string, list: string, isWide?: boolean, children: (close: () => void) => any}} props list: the address of the list
 */
export function RoutePanel({ label, list, isWide, children }) {
  const navigate = useNavigate();
  const { search, state } = useLocation();

  function showList() {
    if (state?.fromList) navigate(-1); // the same as the back button
    else navigate({ pathname: list, search }, { replace: true, preventScrollReset: true });
  }

  return (
    <SidePanel label={label} isWide={isWide} onClosed={showList}>
      {children}
    </SidePanel>
  );
}

/** Opens the panel. The search, the tab and the page of the list stay in the address, and the list does not move. */
export function PanelLink({ to, ...props }) {
  const { search } = useLocation();
  return <Link to={{ pathname: to, search }} state={{ fromList: true }} preventScrollReset {...props} />;
}
