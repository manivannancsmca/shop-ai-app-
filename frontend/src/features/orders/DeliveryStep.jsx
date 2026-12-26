import { useId } from "react";
import { Icon } from "../../shop/Icon.jsx";
import { findProblem, formatDeliveryDay, groupByDay, isChosen } from "./deliveryTimes.js";

/**
 * The step "Delivery" of the checkout. In a big city, the customer can choose a time. Everywhere else, a courier comes.
 * @param {{pinCode: string, times: object, chosen: {windowId: number, day: string} | null,
 *   error?: string, onChoose: (chosen: object | null) => void}} props
 *   pinCode: empty until it had 6 digits. times: from useDeliveryTimes. chosen: null is the normal delivery.
 *   error: from the server, for example because the time was full a moment ago
 */
export function DeliveryStep({ pinCode, times, chosen, error, onChoose }) {
  const id = useId();
  const slots = times.data?.slots ?? [];
  const problem = error ?? (times.data ? findProblem(slots, chosen) : null);

  return (
    <section className="cart-step delivery-step">
      <h2 id={`${id}-title`}>Delivery</h2>
      {times.isError && (
        <p className="payment-note">
          <Icon name="alert" />
          <span>
            We could not load the delivery times.{" "}
            <button type="button" className="link-button" onClick={() => times.refetch()}>
              Try again
            </button>
          </span>
        </p>
      )}
      {slots.length === 0 && !chosen ? (
        <p className="payment-note">
          <Icon name="truck" /> {explain(pinCode, times)}
        </p>
      ) : (
        <div role="radiogroup" aria-labelledby={`${id}-title`} aria-describedby={problem ? `${id}-error` : undefined}
          aria-invalid={Boolean(problem)} tabIndex={-1}>
          <Choice id={id} isChecked={chosen === null} onChoose={() => onChoose(null)}>
            <strong>Normal delivery</strong> <span>{times.data?.city ? "by courier, in 2 to 4 working days" : "by courier"}</span>
          </Choice>
          {slots.length > 0 && <p className="quiet">Or choose a time in {times.data.city}. It is free too.</p>}
          <ul>
            {groupByDay(slots).map(([day, slotsOfDay]) => (
              <li key={day}>
                <span className="delivery-day" id={`${id}-${day}`}>
                  {formatDeliveryDay(day)}
                </span>
                {slotsOfDay.map((slot) => (
                  <Choice key={slot.windowId} id={id} day={`${id}-${day}`} isChecked={isChosen(slot, chosen)}
                    isFull={slot.full} onChoose={() => onChoose({ windowId: slot.windowId, day: slot.day })}>
                    {slot.time}
                  </Choice>
                ))}
              </li>
            ))}
          </ul>
          {problem && (
            <p id={`${id}-error`} className="error-text">
              {problem}
            </p>
          )}
        </div>
      )}
    </section>
  );
}

function explain(pinCode, times) {
  if (!pinCode) {
    return "Enter your PIN code first. In big cities, you can choose a delivery time.";
  }
  if (times.isError) {
    return "Without a chosen time, a courier brings your order.";
  }
  if (times.isPending) {
    return "One moment, we look for delivery times...";
  }
  return times.data?.city === null
    ? "A courier brings your order. You can choose a delivery time only in big cities."
    : "A courier brings your order. There are no delivery times to choose now.";
}

/** "name" makes one group of all choices, so the arrow keys work. CheckoutForm does not send it. */
function Choice({ id, day, isChecked, isFull = false, onChoose, children }) {
  const textId = useId();
  return (
    <label className="delivery-choice">
      <input type="radio" name="deliveryChoice" checked={isChecked} disabled={isFull && !isChecked} onChange={onChoose}
        aria-labelledby={day && `${day} ${textId}`} />
      <span id={textId}>
        {children}
        {isFull && <small> Full</small>}
      </span>
    </label>
  );
}
