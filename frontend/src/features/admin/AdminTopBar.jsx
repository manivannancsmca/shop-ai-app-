import { useMutation } from "@tanstack/react-query";
import { useEffect, useRef, useState } from "react";
import { Link, useLocation, useNavigate, useSearchParams } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { SuggestInput } from "../../shop/SuggestInput.jsx";
import { useAuth } from "../auth/AuthProvider.jsx";
import { useAdminSuggestions } from "./useAdminSuggestions.js";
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

function SearchBox() {
  const { pathname } = useLocation();
  const [params] = useSearchParams();
  // Other pages also use ?q=, for their own filter
  const currentText = pathname === "/admin/search" ? (params.get("q") ?? "") : "";
  // "key" makes a new form when the search changes, so it always shows the current search
  return <SearchForm key={currentText} searchedText={currentText} />;
}

/** "KD-12" opens the order. Every other text searches products and customers. Ctrl+K jumps into the box. */
function SearchForm({ searchedText }) {
  const navigate = useNavigate();
  const [text, setText] = useState(searchedText);
  const suggestions = useAdminSuggestions(text);
  const input = useRef(null);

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

  function search(searchText) {
    const orderNumber = searchText.match(/^kd-(\d+)$/i);
    if (orderNumber) {
      setText("");
      navigate(`/admin/orders/${orderNumber[1]}`);
    } else if (searchText) {
      setText(searchText);
      navigate(`/admin/search?q=${encodeURIComponent(searchText)}`);
    }
  }

  function submit(event) {
    event.preventDefault();
    search(new FormData(event.target).get("q").trim());
  }

  return (
    <form className="admin-search" role="search" onSubmit={submit}>
      <Icon name="search" />
      <SuggestInput ref={input} text={text} onTextChange={setText} suggestions={suggestions}
        onChoose={(suggestion) => search(suggestion.text)}
        aria-label="Search products, customers or an order number" aria-keyshortcuts="Control+K Meta+K"
        placeholder="Search products, customers or an order like KD-12" maxLength={200} required />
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
