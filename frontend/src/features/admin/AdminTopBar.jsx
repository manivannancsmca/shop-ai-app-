import { useMutation } from "@tanstack/react-query";
import { useEffect, useRef } from "react";
import { Link, useLocation, useNavigate, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { useWaitingWork } from "./waitingWork.js";

export function AdminTopBar() {
  return (
    <div className="admin-bar">
      <button className="icon-button menu-button" popoverTarget="admin-menu" aria-label="Menu">
        <Icon name="menu" />
      </button>
      <SearchBox />
      <WaitingWork />
      <AdminUser />
    </div>
  );
}

/** "KD-12" opens the order. Every other text searches products and customers. Ctrl+K jumps into the box. */
function SearchBox() {
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [params] = useSearchParams();
  const input = useRef(null);
  // Other pages also use ?q=, for their own filter
  const currentText = pathname === "/admin/search" ? (params.get("q") ?? "") : "";

  useEffect(() => {
    function focusSearch(event) {
      if ((event.ctrlKey || event.metaKey) && !event.shiftKey && !event.altKey && event.key.toLowerCase() === "k") {
        event.preventDefault(); // the browser would open its own search
        input.current.select();
      }
    }
    window.addEventListener("keydown", focusSearch);
    return () => window.removeEventListener("keydown", focusSearch);
  }, []);

  function search(event) {
    event.preventDefault();
    const text = new FormData(event.target).get("q").trim();
    if (!text) {
      return; // only spaces
    }
    const orderNumber = text.match(/^kd-(\d+)$/i);
    navigate(orderNumber ? `/admin/orders/${orderNumber[1]}` : `/admin/search?q=${encodeURIComponent(text)}`);
    event.target.reset();
  }

  // "key" makes a new input when the search changes, so it always shows the current search
  return (
    <form className="admin-search" role="search" onSubmit={search}>
      <Icon name="search" />
      <input key={currentText} ref={input} type="search" name="q" defaultValue={currentText}
        aria-label="Search products, customers or an order number" aria-keyshortcuts="Control+K Meta+K"
        placeholder="Search products, customers or an order like KD-12" maxLength={200} autoComplete="off" required />
      <kbd aria-hidden="true">Ctrl K</kbd>
      <button className="search-button" aria-label="Search">
        <Icon name="search" />
        <span>Search</span>
      </button>
    </form>
  );
}

/** The bell. It opens a list of the work that waits for the admin. */
function WaitingWork() {
  const work = useWaitingWork().filter((item) => item.total > 0);
  return (
    <>
      <button className="icon-button" popoverTarget="waiting-work" aria-label={`Waiting work: ${work.length}`}>
        <Icon name="bell" />
        {work.length > 0 && <span className="bell-count">{work.length}</span>}
      </button>
      <div id="waiting-work" className="bar-menu" popover="auto">
        <h2>Needs you now</h2>
        {work.length === 0 && <p className="quiet">Nothing is waiting.</p>}
        <ul>
          {work.map(({ link, text, total }) => (
            <li key={text}>
              <Link to={link}>
                {text} <strong>{total}</strong>
              </Link>
            </li>
          ))}
        </ul>
      </div>
    </>
  );
}

function AdminUser() {
  const { signOut } = useAuth();
  const logout = useMutation({ mutationFn: signOut });
  return (
    <>
      <button className="user-button" popoverTarget="admin-user">
        <span className="avatar" aria-hidden="true">
          A
        </span>
        <span className="user-name">Admin</span>
        <Icon name="down" />
      </button>
      <div id="admin-user" className="bar-menu" popover="auto">
        <button className="bar-menu-button" onClick={() => logout.mutate()} disabled={logout.isPending}>
          <Icon name="signOut" /> Sign out
        </button>
        <ErrorMessage error={logout.error} />
      </div>
    </>
  );
}
