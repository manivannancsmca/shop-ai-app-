import { Badge } from "./Badge.jsx";

export function AlertStatus({ alert }) {
  return alert.endedAt ? <Badge tone="success">Solved</Badge> : <Badge tone="error">Still there</Badge>;
}
