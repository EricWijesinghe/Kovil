/** Topic chips for Ask the community (C-20). Values match the server's allowed topics. */
export const QUESTION_TOPICS = ["SIZE", "STYLING", "SKIN_TYPE", "OTHER"] as const;

export type QuestionTopic = (typeof QUESTION_TOPICS)[number];

/** Opens on Styling, as in the prototype. */
export const DEFAULT_QUESTION_TOPIC: QuestionTopic = "STYLING";

/** i18n key for a topic chip label. */
export const questionTopicKey = (topic: QuestionTopic): string => `shop.search.topic.${topic}`;
