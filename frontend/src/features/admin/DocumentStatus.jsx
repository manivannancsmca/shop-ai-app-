import { Badge } from "./Badge.jsx";
import { documentStatus } from "./documentTexts.js";

export function DocumentStatus({ document }) {
  const title = documentStatus(document);
  return <Badge tone={title === "Published" ? "success" : "warning"}>{title}</Badge>;
}
