import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Pattern;

/**
 * The chatbot's "brain": combines a small rule-based layer (greetings,
 * thanks, farewells, help) with the statistical FAQ matcher in
 * {@link KnowledgeBase}. Unanswered questions are logged so the bot's
 * knowledge base can be extended (a lightweight stand-in for periodic
 * retraining).
 */
public class ChatEngine {

    private static final Pattern GREETING = Pattern.compile(
            "\\b(hi|hello|hey|hiya|greetings|good\\s(morning|afternoon|evening))\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern FAREWELL = Pattern.compile(
            "\\b(bye|goodbye|see\\syou|farewell|exit|quit)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern THANKS = Pattern.compile(
            "\\b(thanks|thank\\syou|thx|appreciate\\sit)\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern HOW_ARE_YOU = Pattern.compile(
            "\\bhow\\s+(are|r)\\s+you\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern WHO_ARE_YOU = Pattern.compile(
            "\\bwho\\s+are\\s+you\\b|\\byour\\s+name\\b", Pattern.CASE_INSENSITIVE);
    private static final Pattern MY_NAME = Pattern.compile(
            "\\bmy\\s+name\\b|\\bwhat.?s\\s+my\\s+name\\b", Pattern.CASE_INSENSITIVE);

    private final KnowledgeBase knowledgeBase;
    private final List<String[]> history = new ArrayList<>(); // [role, text]
    private final Path unansweredLog;
    private final Random random = new Random();

    private static final String[] GREETING_REPLIES = {
            "Hello! How can I help you today?",
            "Hi there! What can I do for you?",
            "Hey! Ask me anything about your account, billing, or support."
    };
    private static final String[] FAREWELL_REPLIES = {
            "Goodbye! Have a great day.",
            "See you next time!",
            "Bye! Feel free to come back if you have more questions."
    };
    private static final String[] THANKS_REPLIES = {
            "You're welcome!",
            "Happy to help!",
            "Anytime!"
    };
    private static final String[] FALLBACK_REPLIES = {
            "I'm not sure I understand. Could you rephrase that, or ask about accounts, billing, shipping, or technical issues?",
            "I don't have an answer for that yet. You can teach me one from the Teach panel, or try rephrasing your question.",
            "Hmm, I couldn't find a good match for that. Try asking in a different way, or contact support@example.com."
    };

    public ChatEngine(KnowledgeBase knowledgeBase, Path unansweredLog) {
        this.knowledgeBase = knowledgeBase;
        this.unansweredLog = unansweredLog;
    }

    /** Processes one user turn and returns the bot's reply. */
    public String respond(String userInput) {
        if (userInput == null || userInput.isBlank()) {
            return "Please type a question and I'll do my best to answer it.";
        }

        history.add(new String[]{"user", userInput});
        String reply = generateReply(userInput.strip());
        history.add(new String[]{"bot", reply});
        return reply;
    }

    private String generateReply(String input) {
        // --- Rule-based layer: fast, deterministic responses for small talk ---
        if (FAREWELL.matcher(input).find()) {
            return pick(FAREWELL_REPLIES);
        }
        if (THANKS.matcher(input).find()) {
            return pick(THANKS_REPLIES);
        }
        if (MY_NAME.matcher(input).find()) {
            return "I don't actually know your name — I have no way to see who's typing. " +
                    "Feel free to tell me, or ask me something I can help with!";
        }
        if (WHO_ARE_YOU.matcher(input).find()) {
            return "I'm SupportBot — a Java chatbot that uses simple NLP to match your " +
                    "questions to trained answers.";
        }
        if (HOW_ARE_YOU.matcher(input).find()) {
            return "I'm running smoothly, thanks for asking! What can I help you with?";
        }
        if (GREETING.matcher(input).find() && input.split("\\s+").length <= 4) {
            return pick(GREETING_REPLIES);
        }

        // --- Statistical FAQ matching layer ---
        Optional<KnowledgeBase.Match> match = knowledgeBase.findBestMatch(input);
        if (match.isPresent()) {
            return match.get().entry().getAnswer();
        }

        // --- Fallback: log the miss and offer near-matches if any exist ---
        logUnanswered(input);
        List<KnowledgeBase.Match> topMatches = knowledgeBase.findTopMatches(input, 2);
        StringBuilder sb = new StringBuilder(pick(FALLBACK_REPLIES));
        if (!topMatches.isEmpty() && topMatches.get(0).score() > 0.12) {
            sb.append("\nDid you mean: \"").append(topMatches.get(0).entry().getQuestion()).append("\"?");
        }
        return sb.toString();
    }

    private void logUnanswered(String input) {
        if (unansweredLog == null) return;
        try {
            String ts = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            Files.writeString(unansweredLog, ts + " | " + input + System.lineSeparator(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException ignored) {
            // Logging is best-effort; failing to log should never crash the chat.
        }
    }

    private String pick(String[] options) {
        return options[random.nextInt(options.length)];
    }

    public List<String[]> getHistory() {
        return Collections.unmodifiableList(history);
    }

    public KnowledgeBase getKnowledgeBase() {
        return knowledgeBase;
    }
}
