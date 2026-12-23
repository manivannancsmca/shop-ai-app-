import { Link } from "react-router";

export function NotFoundPage() {
  return (
    <>
      <title>Not found | Kadai</title>
      <h1>We cannot find this page</h1>
      <Link to="/">Go to the start page</Link>
    </>
  );
}
