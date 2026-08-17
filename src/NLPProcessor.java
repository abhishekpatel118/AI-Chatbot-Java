import java.util.*;
import java.util.regex.Pattern;

/**
 * A small, dependency-free NLP pipeline used to turn raw user text into a
 * normalized "bag of words" that can be compared against FAQ entries.
 *
 * Pipeline stages (classic IR / NLP preprocessing):
 *   1. Lowercasing
 *   2. Tokenization (regex word-splitting)
 *   3. Stopword removal
 *   4. Lightweight suffix-stripping stemmer (Porter-style, simplified)
 *   5. Term-frequency vectorization
 *   6. Cosine similarity scoring against candidate documents
 */
public class NLPProcessor {

    private static final Pattern WORD_PATTERN = Pattern.compile("[a-zA-Z']+");

    private static final Set<String> STOPWORDS = Set.of(
            "a", "an", "the", "is", "are", "was", "were", "am", "i", "you", "he",
            "she", "it", "we", "they", "do", "does", "did", "can", "could", "would",
            "should", "will", "shall", "to", "of", "in", "on", "at", "for", "with",
            "and", "or", "but", "me", "please", "hi", "hello", "there",
            "how", "what", "when", "where", "why", "who", "this", "that", "so", "up"
            // NOTE: "my" and "your" are deliberately NOT stopwords — they carry
            // meaning (whose name/account/order is being asked about) and
            // stripping them made "what is my name" collapse to the same
            // bag-of-words as the trained "What is your name?" FAQ.
    );

    /** Tokenizes, lowercases, strips stopwords/punctuation, and stems each token. */
    public List<String> preprocess(String text) {
        List<String> tokens = new ArrayList<>();
        if (text == null) return tokens;

        var matcher = WORD_PATTERN.matcher(text.toLowerCase());
        while (matcher.find()) {
            String token = matcher.group();
            if (token.length() < 2 || STOPWORDS.contains(token)) {
                continue;
            }
            tokens.add(stem(token));
        }
        return tokens;
    }

    /**
     * Simplified suffix-stripping stemmer. Not a full Porter implementation,
     * but enough to fold plurals/verb-forms ("shipping" ~ "ship", "invoices" ~
     * "invoice") together so keyword matching is more forgiving.
     */
    public String stem(String word) {
        String w = word;
        if (w.endsWith("ies") && w.length() > 4) {
            return w.substring(0, w.length() - 3) + "y";
        }
        if (w.endsWith("ing") && w.length() > 5) {
            return w.substring(0, w.length() - 3);
        }
        if (w.endsWith("ed") && w.length() > 4) {
            return w.substring(0, w.length() - 2);
        }
        if (w.endsWith("es") && w.length() > 4) {
            return w.substring(0, w.length() - 2);
        }
        if (w.endsWith("s") && !w.endsWith("ss") && w.length() > 3) {
            return w.substring(0, w.length() - 1);
        }
        return w;
    }

    /** Builds a term-frequency map from a list of tokens. */
    public Map<String, Integer> termFrequency(List<String> tokens) {
        Map<String, Integer> tf = new HashMap<>();
        for (String t : tokens) {
            tf.merge(t, 1, Integer::sum);
        }
        return tf;
    }

    /**
     * Cosine similarity between two term-frequency vectors. Returns a value
     * in [0, 1], where 1 means identical bag-of-words composition.
     */
    public double cosineSimilarity(Map<String, Integer> a, Map<String, Integer> b) {
        if (a.isEmpty() || b.isEmpty()) return 0.0;

        Set<String> vocabulary = new HashSet<>(a.keySet());
        vocabulary.addAll(b.keySet());

        double dot = 0.0, magA = 0.0, magB = 0.0;
        for (String term : vocabulary) {
            int va = a.getOrDefault(term, 0);
            int vb = b.getOrDefault(term, 0);
            dot += (double) va * vb;
            magA += (double) va * va;
            magB += (double) vb * vb;
        }
        if (magA == 0 || magB == 0) return 0.0;
        return dot / (Math.sqrt(magA) * Math.sqrt(magB));
    }

    /** Jaccard overlap between two token sets — used as a secondary signal. */
    public double jaccardSimilarity(Collection<String> a, Collection<String> b) {
        Set<String> setA = new HashSet<>(a);
        Set<String> setB = new HashSet<>(b);
        if (setA.isEmpty() && setB.isEmpty()) return 0.0;

        Set<String> intersection = new HashSet<>(setA);
        intersection.retainAll(setB);
        Set<String> union = new HashSet<>(setA);
        union.addAll(setB);

        return union.isEmpty() ? 0.0 : (double) intersection.size() / union.size();
    }
}
