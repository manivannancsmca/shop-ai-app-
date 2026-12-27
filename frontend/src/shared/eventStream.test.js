import { expect, test } from "vitest";
import { readEvents } from "./eventStream.js";

/** A response that arrives in these pieces. */
function responseOf(...pieces) {
  const encoder = new TextEncoder();
  return new Response(
    new ReadableStream({
      start(controller) {
        pieces.forEach((piece) => controller.enqueue(encoder.encode(piece)));
        controller.close();
      },
    }),
  );
}

test("reads events that arrive in pieces, and skips comments", async () => {
  const events = [];
  const response = responseOf(
    'event: text\ndata: {"te',
    'xt":"Bread."}\n\n: still working\n\neve',
    'nt:answer\ndata:{"text":"Bread. ₹45"}\n\n', // without a space it is correct too
  );

  await readEvents(response, (name, data) => events.push([name, data.text]));

  expect(events).toEqual([["text", "Bread."], ["answer", "Bread. ₹45"]]);
});
