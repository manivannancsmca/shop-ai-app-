import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { request } from "../../../shared/httpClient.js";

const CHAT = ["admin", "ask"];

/**
 * All questions of this chat: [{ id, question, understood }]. "understood" is the answer of our AI: the topic, the days
 * and the filter. The numbers and the lists are not in it. ShopAnswer.jsx reads them from the shop.
 * The chat is only in the memory of the browser, so it is still there when the admin opens an order and comes back.
 */
export function useAskChat() {
  return useQuery({ queryKey: CHAT, queryFn: () => [], staleTime: Infinity, gcTime: Infinity });
}

/**
 * mutate({ text }) asks a new question.
 * mutate({ text, turn, topic }) corrects an answer: the admin clicked the right topic.
 */
export function useAskAdmin() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: ({ text, turn, topic }) => {
      // Kadai needs it for "And last month?"
      const earlierTopic = turn ? null : (queryClient.getQueryData(CHAT)?.at(-1)?.understood.topic ?? null);
      return request("POST", "/api/admin/assistant/questions", { text, chosenTopic: topic ?? null, earlierTopic });
    },
    onSuccess: (understood, { text, turn }) =>
      queryClient.setQueryData(CHAT, (turns = []) =>
        turn
          ? turns.map((old) => (old.id === turn.id ? { ...old, understood } : old))
          : [...turns, { id: crypto.randomUUID(), question: text, understood }],
      ),
  });
}

export function useNewAskChat() {
  const queryClient = useQueryClient();
  return () => queryClient.setQueryData(CHAT, []);
}

/** The admin wants to see the list without the word that we searched. */
export function useForgetWord(turnId) {
  const queryClient = useQueryClient();
  return () =>
    queryClient.setQueryData(CHAT, (turns) =>
      turns.map((turn) => (turn.id === turnId ? { ...turn, understood: { ...turn.understood, word: "" } } : turn)),
    );
}
