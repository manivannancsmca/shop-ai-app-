import { useRef, useState } from "react";
import { Button } from "../../shop/Button.jsx";
import { SpeechRecognition } from "./voice.js";
import { VoiceButton } from "./VoiceButton.jsx";

/** A copied text can have several lines, but a question is one line. */
export function readQuestion(form) {
  return new FormData(form).get("text").replaceAll(/\s+/g, " ").trim();
}

/** draft is a text for the start, or undefined. onStop is undefined if Kadai is not working. isLocked: the customer has to wait until the new chat is ready. */
export function QuestionForm({ draft, onSubmit, onStop, isLocked }) {
  const input = useRef(null);
  const [voiceError, setVoiceError] = useState(null);

  /** The field grows with a long question. But the Enter key sends the question, like in every chat. */
  function sendWithEnter(event) {
    // isComposing: some languages use the Enter key to choose a word
    if (event.key === "Enter" && !event.nativeEvent.isComposing) {
      event.preventDefault();
      event.target.form.requestSubmit();
    }
  }

  return (
    <form className="chat-form" onSubmit={onSubmit}>
      <label htmlFor="question" className="visually-hidden">
        Your message
      </label>
      <div className="chat-box">
        <textarea ref={input} id="question" name="text" rows={1} maxLength={500} required autoComplete="off"
          placeholder="Write your question" defaultValue={draft} readOnly={Boolean(onStop) || isLocked} onKeyDown={sendWithEnter} />
        {SpeechRecognition && !onStop && (
          <VoiceButton disabled={isLocked} onError={setVoiceError} onText={(text) => (input.current.value = text)} />
        )}
        {onStop ? (
          <Button type="button" icon="stop" onClick={onStop}>
            Stop
          </Button>
        ) : (
          <Button icon="up" disabled={isLocked}>
            Send
          </Button>
        )}
      </div>
      {voiceError && <p role="alert">{voiceError}</p>}
      {SpeechRecognition && !onStop && (
        <p className="voice-note">
          If you click "Speak", your browser may send your voice to its maker, for example Google or Microsoft. We get
          only the text.
        </p>
      )}
    </form>
  );
}
