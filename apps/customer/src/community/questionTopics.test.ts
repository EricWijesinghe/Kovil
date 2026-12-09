import { DEFAULT_QUESTION_TOPIC, QUESTION_TOPICS, questionTopicKey } from "./questionTopics";

describe("question topics", () => {
  it("offers the four server topics and opens on Styling", () => {
    expect([...QUESTION_TOPICS]).toEqual(["SIZE", "STYLING", "SKIN_TYPE", "OTHER"]);
    expect(DEFAULT_QUESTION_TOPIC).toBe("STYLING");
  });

  it("maps each topic to its label key", () => {
    expect(questionTopicKey("SKIN_TYPE")).toBe("shop.search.topic.SKIN_TYPE");
  });
});
