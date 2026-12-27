export const SUPPORT_TITLES = {
  OPEN: "Waiting for an answer",
  ANSWERED: "Answered",
};
/** A conversation is the first question and what the customer wrote later. Only its last text can wait for an answer. */
export const getLastText = (question) => question.followUps.at(-1) ?? question;

export const isWaiting = (question) => getLastText(question).status === "OPEN";

export const SUPPORT_TONES = { OPEN: "warning", ANSWERED: "success" };
