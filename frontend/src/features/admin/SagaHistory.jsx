import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { formatDateTime } from "../../shared/formatters.js";
import { useAdminList } from "./adminHooks.js";
import { EVENT_TITLES, noteForAdmin, SERVICE_TITLES, WAITING_TEXTS, writeDelay } from "./sagaTexts.js";

/** What each service did for this order. The customer sees only the simple history, not this. */
export function SagaHistory({ orderId }) {
  const { data: saga, error } = useAdminList(`/api/admin/orders/${orderId}/saga`, "", (answer) => answer.waitingFor);

  return (
    <>
      <h3>Behind the scenes</h3>
      <ErrorMessage error={error} />
      {saga?.waitingFor && (
        <p className="notice">
          {saga.stuck && <strong>This order is stuck. </strong>}
          {WAITING_TEXTS[saga.waitingFor]} Since {formatDateTime(saga.waitingSince)}.
          {saga.stuck && " Please check if this program is running."}
        </p>
      )}
      {saga?.events.length === 0 && <p>This order is older than this list, so there are no events.</p>}
      {saga?.events.length > 0 && <EventTable events={saga.events} />}
    </>
  );
}

function EventTable({ events }) {
  return (
    <div className="table-box">
      <table>
        <thead>
          <tr>
            <th>When</th>
            <th>Who</th>
            <th>What happened</th>
          </tr>
        </thead>
        <tbody>
          {events.map((event, index) => {
            const delay = writeDelay(event);
            return (
              <tr key={index}>
                <td>
                  {formatDateTime(event.occurredAt)}
                  {delay && <p className="quiet">{delay}</p>}
                </td>
                <td>{SERVICE_TITLES[event.service]}</td>
                <td>
                  {EVENT_TITLES[event.eventType] ?? event.eventType}
                  <p className="quiet">
                    {event.eventType}
                    {event.returnId && `, return ${event.returnId}`}
                    {event.note && `. ${noteForAdmin(event.note)}`}
                  </p>
                </td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
