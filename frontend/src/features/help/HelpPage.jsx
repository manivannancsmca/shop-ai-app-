import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { EmptyState } from "../../shop/EmptyState.jsx";
import { Icon } from "../../shop/Icon.jsx";
import { Loading } from "../../shop/Loading.jsx";
import { request } from "../../shared/httpClient.js";

export function HelpPage() {
  const { data: documents, error } = useQuery({
    queryKey: ["help"],
    queryFn: () => request("GET", "/api/knowledge/documents"),
  });

  return (
    <>
      <title>Help | Kadai</title>
      <h1>Help</h1>
      <ErrorMessage error={error} />
      {!documents && !error && <Loading />}
      {documents?.length === 0 && <EmptyState icon="document" text="There are no help pages yet." />}
      <ul className="help-list">
        {documents?.map((document) => (
          <li key={document.id}>
            <Link className="card" to={`/help/${document.id}`}>
              <Icon name="document" /> <span>{document.title}</span> <Icon name="arrow" />
            </Link>
          </li>
        ))}
      </ul>
      <p>
        You can also <Link to="/assistant">ask Kadai</Link> or <Link to="/support">ask our team</Link>.
      </p>
    </>
  );
}
