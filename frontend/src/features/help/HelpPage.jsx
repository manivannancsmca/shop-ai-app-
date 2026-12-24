import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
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
      {documents?.length === 0 && <p>There are no help pages yet.</p>}
      <ul className="help-list">
        {documents?.map((document) => (
          <li key={document.id}>
            <Link to={`/help/${document.id}`}>{document.title}</Link>
          </li>
        ))}
      </ul>
      <p>
        You can also <Link to="/assistant">ask Kadai</Link>.
      </p>
    </>
  );
}
