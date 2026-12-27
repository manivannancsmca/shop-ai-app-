const SCRIPT = "https://checkout.razorpay.com/v1/checkout.js";

let loading = null;

/** Loads Razorpay's code only when a customer wants to pay. It must come from Razorpay, so we keep no copy. */
function loadRazorpay() {
  loading ??= new Promise((resolve, reject) => {
    const script = document.createElement("script");
    script.src = SCRIPT;
    script.onload = resolve;
    script.onerror = () => {
      loading = null; // the next click tries again
      script.remove();
      reject(new Error("The payment window could not open. Check your internet connection and try again."));
    };
    document.head.append(script);
  });
  return loading;
}

/**
 * Opens Razorpay's payment window on top of the page. The customer writes the card number there, so we never see it.
 * If a card is refused, the customer can try again in the same window.
 * @param {{ keyId: string, providerOrderId: string, amount: number, currency: string }} payment from payment-service
 * @param {string} description for example "Order KD-10001"
 * @param {number} secondsLeft after this time, nobody can pay in the window any more
 * @returns {Promise<boolean>} true: Razorpay says that it is paid. false: the customer closed the window
 */
export async function openPaymentWindow(payment, description, secondsLeft) {
  await loadRazorpay();
  return new Promise((resolve) => {
    new window.Razorpay({
      key: payment.keyId,
      order_id: payment.providerOrderId,
      amount: payment.amount,
      currency: payment.currency,
      name: "Kadai",
      description,
      timeout: secondsLeft,
      theme: { color: "#1e7c2e" }, // --primary in tokens.css
      handler: () => resolve(true),
      modal: { ondismiss: () => resolve(false), confirm_close: true },
    }).open();
  });
}
