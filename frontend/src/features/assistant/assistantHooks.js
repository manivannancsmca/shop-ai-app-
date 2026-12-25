import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ApiError, request, requestEvents } from "../../shared/httpClient.js";

const CHAT = ["assistant", "chat"];
const USAGE = ["assistant", "usage"];

/**
 * The open chat: { id, messages, current }. "current" is the question that Kadai answers now:
 * { question, text, stop }. It is undefined if there is none.
 * The chat is only in the memory of the browser, but not inside the page. So it is still there when the customer opens a product and comes back.
 */
export function useChat() {
  return useQuery({
    queryKey: CHAT,
    queryFn: () => ({ id: crypto.randomUUID(), messages: [] }),
    staleTime: Infinity,
    gcTime: Infinity,
  });
}

/**
 * Sends a question. While Kadai writes, chat.current.text grows sentence by sentence.
 * The last event has the complete answer, and it replaces this text: it also has the product cards,
 * and sometimes our checks did not like the end of the text.
 */
export function useAsk(chatId) {
  const queryClient = useQueryClient();

  function changeChat(change) {
    // The customer can sign out or start a new chat while we are waiting. Then we change nothing
    queryClient.setQueryData(CHAT, (chat) => (chat?.id === chatId ? { ...chat, ...change(chat) } : chat));
  }

  return useMutation({
    mutationFn: async (question) => {
      const controller = new AbortController();
      let text = "";
      let answer = null;

      function onEvent(name, data) {
        if (name === "error") throw new ApiError(503, data.code, data.detail);
        if (name === "answer") answer = data;
        if (name === "text") {
          text = data.text;
          changeChat((chat) => ({ current: { ...chat.current, text } }));
        }
      }

      changeChat(() => ({ current: { question, text, stop: () => controller.abort() } }));
      try {
        await requestEvents(`/api/ai/chats/${chatId}/messages`, { text: question }, onEvent, controller.signal);
      } catch (error) {
        if (!controller.signal.aborted) throw error;
        return { question, stoppedText: text };
      }
      if (!answer) {
        throw new ApiError(503, "NO_ANSWER", "Kadai could not finish the answer. Please ask again.");
      }
      return { question, answer };
    },
    onSuccess: (message) => changeChat((chat) => ({ messages: [...chat.messages, message] })),
    onSettled: () => {
      changeChat(() => ({ current: undefined }));
      // The used tokens. And maybe the admin switched the assistant off, then the page must show it
      queryClient.invalidateQueries({ queryKey: USAGE });
    },
  });
}

/** Tells us if an answer was helpful. The chat remembers it, so the question does not come again. */
export function useRateAnswer(chatId, answerId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (rating) => request("POST", `/api/ai/chats/${chatId}/answers/${answerId}/rating`, rating),
    onSuccess: (_, { helpful }) =>
      queryClient.setQueryData(CHAT, (chat) => ({
        ...chat,
        messages: chat.messages.map((message) =>
          message.answer?.answerId === answerId ? { ...message, answer: { ...message.answer, isRated: true, isHelpful: helpful } } : message,
        ),
      })),
  });
}

/** Deletes the chat on the server too, and starts with an empty one. */
export function useNewChat(chatId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: () => request("DELETE", `/api/ai/chats/${chatId}`),
    onSuccess: () => queryClient.resetQueries({ queryKey: CHAT }),
  });
}

export function useUsage() {
  return useQuery({ queryKey: USAGE, queryFn: () => request("GET", "/api/ai/usage/me") });
}
