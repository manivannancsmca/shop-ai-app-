import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../shared/httpClient.js";

const CHAT = ["assistant", "chat"];
const USAGE = ["assistant", "usage"];

/**
 * The open chat: { id, messages }. It is only in the memory of the browser, but not inside the page.
 * So it is still there when the customer opens a product and comes back.
 */
export function useChat() {
  return useQuery({
    queryKey: CHAT,
    queryFn: () => ({ id: crypto.randomUUID(), messages: [] }),
    staleTime: Infinity,
    gcTime: Infinity,
  });
}

/** Sends a question. The question and the answer are added to the chat together. */
export function useAsk(chatId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (text) => request("POST", `/api/ai/chats/${chatId}/messages`, { text }),
    // Maybe the admin switched the assistant off. Then the page must show it
    onError: () => queryClient.invalidateQueries({ queryKey: USAGE }),
    onSuccess: (answer, question) => {
      queryClient.setQueryData(CHAT, (chat) => {
        // The customer signed out or started a new chat while we were waiting
        if (chat?.id !== chatId) return chat;
        return { ...chat, messages: [...chat.messages, { question, answer }] };
      });
      queryClient.setQueryData(USAGE, (usage) => ({ ...usage, usedPercent: answer.usedPercent }));
    },
  });
}

/** Tells us if an answer was helpful. The chat remembers it, so the question does not come again. */
export function useRateAnswer(chatId, answerId) {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: (rating) => request("POST", `/api/ai/chats/${chatId}/answers/${answerId}/rating`, rating),
    onSuccess: () =>
      queryClient.setQueryData(CHAT, (chat) => ({
        ...chat,
        messages: chat.messages.map((message) =>
          message.answer.answerId === answerId ? { ...message, answer: { ...message.answer, isRated: true } } : message,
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
