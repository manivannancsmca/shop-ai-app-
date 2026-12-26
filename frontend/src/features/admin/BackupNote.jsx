import { formatDateTime } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";

/** Without any backup there is no alert, because a test shop does not need one. So this line says it. */
export function BackupNote() {
  const { data } = useAdminList("/api/admin/alerts/backup");
  if (!data) {
    return null; // still loading, or the service does not answer
  }
  if (!data.newestBackup) {
    return (
      <p className="ai-note error-text">
        There is no backup of the shop. If the disk breaks, all orders are lost. Please run scripts\backup-shop.cmd.
      </p>
    );
  }
  return <p className="quiet ai-note">The last backup of the shop is from {formatDateTime(data.newestBackup)}.</p>;
}
