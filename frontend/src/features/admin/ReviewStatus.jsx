import { Badge } from "./Badge.jsx";

export function ReviewStatus({ status }) {
  return status === "HIDDEN" ? <Badge tone="warning">Hidden</Badge> : <Badge tone="success">Visible</Badge>;
}
