/** Chrome, Edge and Safari can turn speech into text. Firefox cannot, and then this is undefined. */
export const SpeechRecognition = globalThis.SpeechRecognition ?? globalThis.webkitSpeechRecognition;

const MAX_LENGTH = 500; // the same as in the text field

const ERRORS = {
  "not-allowed": "Your browser does not allow the microphone. Please allow it, or write your question.",
  "audio-capture": "We cannot find a microphone. Please write your question.",
  "no-speech": "We did not hear anything. Please try again.",
};

/**
 * The browser sends what it heard in several parts.
 * @param {ArrayLike<ArrayLike<{transcript: string}>>} results
 * @returns {string}
 */
export function joinText(results) {
  return Array.from(results, (result) => result[0].transcript.trim())
    .join(" ")
    .trim()
    .slice(0, MAX_LENGTH);
}

/** @param {string} code from the browser @returns {string | null} null if the customer stopped it */
export function describeVoiceError(code) {
  if (code === "aborted") return null;
  return ERRORS[code] ?? "This did not work. Please write your question.";
}
