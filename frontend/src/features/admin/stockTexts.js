export const REASONS = { NEW_DELIVERY: "New delivery", COUNT_CORRECTION: "Count correction", DAMAGED: "Damaged" };

/** The server sets the last reason, so it is not in the form. */
export const ALL_REASONS = { ...REASONS, CUSTOMER_RETURN: "Customer return" };
