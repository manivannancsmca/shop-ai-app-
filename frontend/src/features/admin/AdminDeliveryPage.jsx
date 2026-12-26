import { useState } from "react";
import { Link } from "react-router";
import { ErrorMessage } from "../../shared/ErrorMessage.jsx";
import { Field } from "../../shared/Field.jsx";
import { useAdminChange, useAdminList } from "./adminHooks.js";
import { Badge } from "./Badge.jsx";
import { ChangeMaxOrders } from "./ChangeMaxOrders.jsx";
import { addDays, today } from "./dashboard/period.js";
import { formatDay } from "./dashboard/texts.js";
import { DateInput } from "./DateInput.jsx";
import { formatWeekdays } from "./deliveryTexts.js";
import { ListBox } from "./ListBox.jsx";
import { useListAddress } from "./listHooks.js";
import { NewDeliveryTime } from "./NewDeliveryTime.jsx";
import { SidePanel } from "./SidePanel.jsx";

const PATH = "/api/admin/delivery-times";
const TABS = [["", "Times"], ["booked", "Orders to bring"], ["closed", "Days without delivery"]];
const LISTS = { "": TimeList, booked: BookedList, closed: ClosedDays };

/** When our own team brings orders in the big cities. Everywhere else, a courier brings them. */
export function AdminDeliveryPage() {
  const address = useListAddress();
  const [panel, setPanel] = useState(null); // "new", or the delivery time that the admin changes
  const [saved, setSaved] = useState("");
  const List = LISTS[address.params.get("show") ?? ""] ?? TimeList;

  function open(next) {
    setSaved("");
    setPanel(next);
  }

  return (
    <div className="list-page">
      <title>Delivery times | Kadai admin</title>
      <div className="ai-head delivery-head">
        <div>
          <h1>Delivery times</h1>
          {!saved && <p className="quiet ai-note">Only in big cities. Customers can choose tomorrow until 6 pm, and up to 7 days ahead.</p>}
          <p className="ai-note saved-note" role="status">
            {saved}
          </p>
        </div>
        <button className="button" onClick={() => open("new")}>
          New delivery time
        </button>
      </div>
      <List address={address} onChange={open} />
      {panel && (
        <SidePanel label={panel === "new" ? "New delivery time" : "Orders for each day"} onClosed={() => setPanel(null)}>
          {(close) =>
            panel === "new" ? (
              <NewDeliveryTime close={close} onSaved={setSaved} />
            ) : (
              <ChangeMaxOrders deliveryTime={panel} close={close} onSaved={setSaved} />
            )
          }
        </SidePanel>
      )}
    </div>
  );
}

function TimeList({ address, onChange }) {
  const { data, error } = useAdminList(PATH);
  return (
    <ListBox name="Delivery times" total={data?.windows.length} error={error} address={address} tabs={TABS} tabName="show"
      emptyText="There are no delivery times yet. Until you create one, a courier brings every order.">
      {/* tabIndex: the keyboard can scroll the list */}
      <div className="table-box row-list delivery-list" tabIndex={0} role="group" aria-label="Delivery times">
        <table>
          <thead>
            <tr>
              <th>City</th>
              <th>Time</th>
              <th>Weekdays</th>
              <th className="number">Orders each day</th>
              <th>Status</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {data?.windows.map((deliveryTime) => (
              <TimeRow key={deliveryTime.id} deliveryTime={deliveryTime} onChange={onChange} />
            ))}
          </tbody>
        </table>
      </div>
    </ListBox>
  );
}

function TimeRow({ deliveryTime, onChange }) {
  const { id, city, time, weekdays, maxOrders, active, version } = deliveryTime;
  const change = useAdminChange("POST", `${PATH}/${id}/${active ? "stop" : "start"}`);
  const name = `${city}, ${time}`;
  return (
    <>
      <tr>
        <td>
          <strong>{city}</strong>
        </td>
        <td>{time}</td>
        <td>{formatWeekdays(weekdays)}</td>
        <td className="number">{maxOrders}</td>
        <td>
          <Badge tone={active ? "success" : undefined}>{active ? "Active" : "Stopped"}</Badge>
        </td>
        <td>
          <div className="delivery-actions">
            <button className="link-button" aria-label={`Change ${name}`} onClick={() => onChange(deliveryTime)}>
              Change
            </button>
            <button className="link-button" aria-label={`${active ? "Stop" : "Start"} ${name}`} disabled={change.isPending}
              onClick={() => change.mutate({ version })}>
              {active ? "Stop" : "Start again"}
            </button>
          </div>
        </td>
      </tr>
      {change.error && (
        <tr className="error-row">
          <td colSpan={6}>
            <ErrorMessage error={change.error} />
          </td>
        </tr>
      )}
    </>
  );
}

/** How many orders we bring at each time, from today on. The link opens these orders. */
function BookedList({ address }) {
  const { data, error } = useAdminList(`${PATH}/booked`);
  return (
    <ListBox name="Times with orders" total={data?.booked.length} error={error} address={address} tabs={TABS} tabName="show"
      isOwnList emptyText="No customer has chosen a delivery time from today on.">
      <div className="table-box row-list booked-list" tabIndex={0} role="group" aria-label="Orders to bring">
        <table>
          <thead>
            <tr>
              <th>Day</th>
              <th>City</th>
              <th>Time</th>
              <th>Orders</th>
              <th>Action</th>
            </tr>
          </thead>
          <tbody>
            {data?.booked.map(({ windowId, day, city, time, orders, maxOrders }) => (
              <tr key={`${day} ${windowId}`}>
                <td>
                  <strong>{day === today() ? "Today" : day === addDays(today(), 1) ? "Tomorrow" : formatDay(day)}</strong>
                </td>
                <td>{city}</td>
                <td>{time}</td>
                <td>
                  {orders} of {maxOrders}
                  <progress max={maxOrders} value={orders} aria-label={`Orders in ${city}, ${formatDay(day)}, ${time}`} />
                </td>
                <td>
                  <Link to={`/admin/orders?${new URLSearchParams({ window: windowId, day, time: `${city}, ${time}` })}`}
                    aria-label={`Show the orders: ${city}, ${formatDay(day)}, ${time}`}>
                    Show the orders
                  </Link>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </ListBox>
  );
}

/** For example public holidays. */
function ClosedDays({ address }) {
  const { data, error } = useAdminList(`${PATH}/closed-days`);
  return (
    <>
      <NewClosedDay />
      <ListBox name="Days without delivery" total={data?.closedDays.length} error={error} address={address} tabs={TABS}
        tabName="show" isOwnList emptyText="There are no such days yet. We never deliver on Sundays, so you do not need them here.">
        <div className="table-box row-list closed-list" tabIndex={0} role="group" aria-label="Days without delivery">
          <table>
            <thead>
              <tr>
                <th>Day</th>
                <th>Orders</th>
                <th>Action</th>
              </tr>
            </thead>
            <tbody>
              {data?.closedDays.map((closed) => (
                <ClosedDayRow key={closed.day} closed={closed} />
              ))}
            </tbody>
          </table>
        </div>
      </ListBox>
    </>
  );
}

function NewClosedDay() {
  const [day, setDay] = useState("");
  const [count, setCount] = useState(0); // a new key makes the field empty again
  const add = useAdminChange("PUT", `${PATH}/closed-days/${day}`, () => {
    setDay("");
    setCount((old) => old + 1);
  });

  function submit(event) {
    event.preventDefault();
    add.mutate();
  }

  return (
    <form className="card closed-form" onSubmit={submit}>
      <Field key={count} label="On this day, our team brings nothing in any city" as={DateInput} min={today()}
        onInput={(event) => setDay(event.target.value)} />
      <button className="button" disabled={add.isPending || !day}>
        Add this day
      </button>
      <ErrorMessage error={add.error} />
    </form>
  );
}

function ClosedDayRow({ closed: { day, orders } }) {
  const remove = useAdminChange("DELETE", `${PATH}/closed-days/${day}`);
  return (
    <tr>
      <td>
        <strong>{formatDay(day)}</strong>
      </td>
      <td>
        {orders === 0 ? "None" : (
          <Badge tone="warning">{orders === 1 ? "1 order for this day" : `${orders} orders for this day`}</Badge>
        )}
      </td>
      <td>
        <button className="link-button" aria-label={`Deliver again on ${formatDay(day)}`} disabled={remove.isPending}
          onClick={() => remove.mutate()}>
          Deliver again
        </button>
        <ErrorMessage error={remove.error} />
      </td>
    </tr>
  );
}
