import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Holds every trained FAQ entry, loads them from disk, and finds the best
 * matching answer for a given user query using the {@link NLPProcessor}.
 *
 * "Training" here is intentionally simple and transparent (per the task's
 * rule-based / lightweight-ML requirement): each FAQ is represented as a
 * term-frequency vector precomputed once at load time. Matching a new
 * query is then a nearest-neighbor search over those vectors using cosine
 * similarity, blended with a Jaccard keyword-overlap signal. New entries
 * taught at runtime are appended to the same in-memory + on-disk store,
 * so the bot's "knowledge" grows across sessions.
 */
public class KnowledgeBase {

    /** Minimum blended similarity score required to trust an FAQ match. */
    public static final double CONFIDENCE_THRESHOLD = 0.32;

    private final NLPProcessor nlp;
    private final List<FAQEntry> entries = new ArrayList<>();
    private final List<Map<String, Integer>> vectors = new ArrayList<>();
    private final Path dataFile;

    public KnowledgeBase(NLPProcessor nlp, Path dataFile) {
        this.nlp = nlp;
        this.dataFile = dataFile;
    }

    /** Loads all FAQ entries from the pipe-delimited data file. */
    public void load() throws IOException {
        if (!Files.exists(dataFile)) {
            throw new FileNotFoundException("Knowledge base file not found: " + dataFile);
        }
        List<String> lines = Files.readAllLines(dataFile, StandardCharsets.UTF_8);
        for (String raw : lines) {
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) continue;

            String[] parts = line.split("\\|", 4);
            if (parts.length < 4) continue;

            String category = parts[0].strip();
            String question = parts[1].strip();
            List<String> keywords = new ArrayList<>();
            for (String k : parts[2].split(",")) {
                if (!k.isBlank()) keywords.add(k.strip());
            }
            String answer = parts[3].strip();

            addEntryInMemory(new FAQEntry(category, question, keywords, answer));
        }
    }

    private void addEntryInMemory(FAQEntry entry) {
        entries.add(entry);
        // Build the vector from the question text AND the keyword list, so
        // both natural phrasing and explicit trigger words contribute.
        StringBuilder combined = new StringBuilder(entry.getQuestion());
        for (String k : entry.getKeywords()) {
            combined.append(' ').append(k).append(' ').append(k); // light boost
        }
        List<String> tokens = nlp.preprocess(combined.toString());
        vectors.add(nlp.termFrequency(tokens));
    }

    /**
     * Teaches the bot a brand-new question/answer pair: adds it to memory
     * immediately and appends it to the on-disk knowledge file so it
     * survives future runs.
     */
    public synchronized void teach(String category, String question, List<String> keywords, String answer)
            throws IOException {
        FAQEntry entry = new FAQEntry(
                category.isBlank() ? "General" : category.strip(),
                question.strip(),
                keywords,
                answer.strip()
        );
        addEntryInMemory(entry);
        Files.writeString(dataFile, System.lineSeparator() + entry.toStorageLine(),
                StandardCharsets.UTF_8, StandardOpenOption.APPEND);
    }

    public int size() {
        return entries.size();
    }

    /** A single scored candidate returned by {@link #findBestMatch}. */
    public record Match(FAQEntry entry, double score) {
    }

    /**
     * Finds the best-matching FAQ entry for a raw user query.
     * Returns an empty Optional if nothing clears the confidence threshold.
     */
    public Optional<Match> findBestMatch(String userText) {
        List<String> queryTokens = nlp.preprocess(userText);
        if (queryTokens.isEmpty()) return Optional.empty();

        Map<String, Integer> queryVector = nlp.termFrequency(queryTokens);

        FAQEntry best = null;
        double bestScore = -1.0;

        for (int i = 0; i < entries.size(); i++) {
            double cosine = nlp.cosineSimilarity(queryVector, vectors.get(i));
            double jaccard = nlp.jaccardSimilarity(queryTokens, vectors.get(i).keySet());
            // Blend: cosine captures term-frequency emphasis, Jaccard rewards
            // pure keyword overlap regardless of length differences.
            double score = (0.7 * cosine) + (0.3 * jaccard);

            if (score > bestScore) {
                bestScore = score;
                best = entries.get(i);
            }
        }

        if (best == null || bestScore < CONFIDENCE_THRESHOLD) {
            return Optional.empty();
        }
        return Optional.of(new Match(best, bestScore));
    }

    /** Returns the top-N matches (for a "did you mean" style fallback). */
    public List<Match> findTopMatches(String userText, int n) {
        List<String> queryTokens = nlp.preprocess(userText);
        Map<String, Integer> queryVector = nlp.termFrequency(queryTokens);

        List<Match> matches = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            double cosine = nlp.cosineSimilarity(queryVector, vectors.get(i));
            double jaccard = nlp.jaccardSimilarity(queryTokens, vectors.get(i).keySet());
            double score = (0.7 * cosine) + (0.3 * jaccard);
            matches.add(new Match(entries.get(i), score));
        }
        matches.sort((a, b) -> Double.compare(b.score(), a.score()));
        return matches.subList(0, Math.min(n, matches.size()));
    }

    public List<FAQEntry> allEntries() {
        return Collections.unmodifiableList(entries);
    }
}
