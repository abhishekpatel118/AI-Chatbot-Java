import java.util.List;

/**
 * Represents one "trained" fact in the chatbot's knowledge base:
 * a category, the canonical question, a set of keywords/synonyms
 * used to widen matching, and the answer to give back.
 */
public class FAQEntry {

    private final String category;
    private final String question;
    private final List<String> keywords;
    private final String answer;

    public FAQEntry(String category, String question, List<String> keywords, String answer) {
        this.category = category;
        this.question = question;
        this.keywords = keywords;
        this.answer = answer;
    }

    public String getCategory() {
        return category;
    }

    public String getQuestion() {
        return question;
    }

    public List<String> getKeywords() {
        return keywords;
    }

    public String getAnswer() {
        return answer;
    }

    /**
     * Serializes this entry back to the pipe-delimited storage format
     * used by data/faqs.txt, so newly taught entries can be persisted.
     */
    public String toStorageLine() {
        return category + "|" + question + "|" + String.join(",", keywords) + "|" + answer;
    }
}
