import { Link, useNavigate } from "react-router";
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

/** "KD-12" opens the order. Every other text searches products and customers. */
function SearchBox() {
  const navigate = useNavigate();

  function search(event) {
    event.preventDefault();
    const text = new FormData(event.target).get("q").trim();
    const orderNumber = text.match(/^kd-(\d+)$/i);
    navigate(orderNumber ? `/admin/orders/${orderNumber[1]}` : `/admin/search?q=${encodeURIComponent(text)}`);
    event.target.reset();
  }

  return (
    <form className="admin-search" role="search" onSubmit={search}>
      <Icon name="search" />
      <input type="search" name="q" aria-label="Search products, customers or an order number"
        placeholder="Search products, customers, KD-12" maxLength={200} required />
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
        <button className="bar-menu-button" onClick={signOut}>
          <Icon name="signOut" /> Sign out
        </button>
      </div>
    </>
  );
}
