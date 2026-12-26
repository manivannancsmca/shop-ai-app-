import { Link } from "react-router";
import { Button } from "../shop/Button.jsx";
import { ErrorCard, ErrorHead, Fruit404 } from "./ErrorCard.jsx";
import { ADMIN_LINKS, SHOP_LINKS } from "./errorLinks.js";

/** For a wrong address in the shop. */
export function NotFoundPage() {
  return <NotFoundCard home="/" homeText="Go to the start page" links={SHOP_LINKS} />;
}

/** A customer opened the admin area. There is no Layout around this page, so it has its own head. */
export function NoAdminPage() {
  return (
    <div className="shop error-page">
      <ErrorHead />
      <main className="error-main">
        <NotFoundPage />
      </main>
    </div>
  );
}

/** For a wrong address in the admin area. Only with links to admin pages, because an admin cannot shop. */
export function AdminNotFoundPage() {
  return (
    <div className="shop not-found">
      <NotFoundCard home="/admin" homeText="Go to the dashboard" links={ADMIN_LINKS} />
    </div>
  );
}

/** The big button already goes to "home", so it is not in the links. */
function NotFoundCard({ home, homeText, links }) {
  return (
    <>
      <title>Not found | Kadai</title>
      <ErrorCard title="We cannot find this page" text="Maybe the address is wrong, or the page is gone."
        picture={<Fruit404 />} links={links.filter(({ to }) => to !== home)} as={Link}>
        <Button as={Link} to={home} icon="home">
          {homeText}
        </Button>
      </ErrorCard>
    </>
  );
}
