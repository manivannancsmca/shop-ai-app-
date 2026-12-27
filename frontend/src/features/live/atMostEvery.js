/**
 * Makes a function that calls "load" at once, but never two times in this time. A call that comes too early is not lost:
 * "load" runs once more at the end. So a hundred new orders in a few seconds are only a few calls to the server.
 * @param {number} milliseconds
 * @param {() => void} load
 */
export function atMostEvery(milliseconds, load) {
  let isPause = false;
  let isWaiting = false;

  function run() {
    isPause = true;
    isWaiting = false;
    setTimeout(() => {
      isPause = false;
      if (isWaiting) run();
    }, milliseconds);
    load();
  }

  return () => {
    if (isPause) isWaiting = true;
    else run();
  };
}
