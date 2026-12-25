import { useEffect, useRef, useState } from "react";
import { Button } from "../../shop/Button.jsx";
import { describeVoiceError, joinText, SpeechRecognition } from "./voice.js";

/**
 * The customer speaks, and the text appears in the field. We do not send it: the customer reads it first,
 * because the browser can hear a wrong word.
 * Show it only if the browser has SpeechRecognition.
 * @param {{onText: (text: string) => void, onError: (text: string | null) => void, disabled: boolean}} props
 */
export function VoiceButton({ onText, onError, disabled }) {
  const recognition = useRef(null);
  const [isListening, setIsListening] = useState(false);

  // The question was sent, or the customer opened another page: do not listen any more
  useEffect(() => () => recognition.current?.abort(), []);

  function start() {
    const speech = new SpeechRecognition();
    speech.lang = "en-IN"; // Kadai speaks only English
    speech.interimResults = true; // show the words while the customer is speaking
    speech.onresult = (event) => onText(joinText(event.results));
    speech.onerror = (event) => onError(describeVoiceError(event.error));
    speech.onend = () => setIsListening(false); // also after an error
    recognition.current = speech;
    onError(null);
    setIsListening(true);
    speech.start();
  }

  return (
    <Button type="button" variant="white" size="small" icon="microphone" disabled={disabled} aria-pressed={isListening}
      onClick={() => (isListening ? recognition.current.stop() : start())}>
      {isListening ? "Listening..." : "Speak"}
    </Button>
  );
}
