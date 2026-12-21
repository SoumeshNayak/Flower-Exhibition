/** Opens the Razorpay checkout popup for an order our backend created. */
declare global {
  interface Window {
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    Razorpay?: any;
  }
}

const SCRIPT_URL = "https://checkout.razorpay.com/v1/checkout.js";

function loadScript(): Promise<void> {
  if (window.Razorpay) return Promise.resolve();
  return new Promise((resolve, reject) => {
    const s = document.createElement("script");
    s.src = SCRIPT_URL;
    s.onload = () => resolve();
    s.onerror = () => reject(new Error("Could not load the payment window. Check your internet connection."));
    document.body.appendChild(s);
  });
}

export interface CheckoutOptions {
  keyId: string;
  orderId: string;
  amountPaise: number;
  name: string;
  email: string;
}

/** Resolves when the user finishes paying. Rejects if the popup is closed without paying. */
export async function openCheckout(opts: CheckoutOptions): Promise<void> {
  await loadScript();
  return new Promise<void>((resolve, reject) => {
    let paid = false;
    const rzp = new window.Razorpay({
      key: opts.keyId,
      order_id: opts.orderId,
      amount: opts.amountPaise,
      currency: "INR",
      name: "Flower Exhibition",
      description: "Registration fee",
      prefill: { name: opts.name, email: opts.email },
      handler: () => {
        paid = true;
        resolve();
      },
      modal: {
        ondismiss: () => {
          if (!paid) reject(new Error("Payment was not completed. You can submit again to retry."));
        },
      },
    });
    rzp.open();
  });
}
