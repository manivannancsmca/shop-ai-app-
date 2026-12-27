/**
 * Reads Server-Sent Events. Each event has two lines, and an empty line after it:
 *
 * event: text
 * data: {"text":"The Whole Wheat Bread fits best."}
 *
 * The browser has EventSource for this, but it cannot send a POST or a token.
 */
export async function readEvents(response, onEvent) {
  const reader = response.body.pipeThrough(new TextDecoderStream()).getReader();
  let waiting = ""; // a piece from the network can end in the middle of an event
  for (;;) {
    const { done, value } = await reader.read();
    if (done) return;
    const events = (waiting + value).split("\n\n");
    waiting = events.pop();
    for (const event of events) {
      const lines = event.split("\n");
      const name = findValue(lines, "event:");
      // A line that starts with ":" is only a comment. The server uses it to see if we are still here
      if (name) onEvent(name, JSON.parse(findValue(lines, "data:")));
    }
  }
}

/** Some servers write a space after the ":", and some do not. */
function findValue(lines, start) {
  return lines.find((line) => line.startsWith(start))?.slice(start.length).trimStart();
}
