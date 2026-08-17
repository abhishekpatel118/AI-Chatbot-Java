import java.nio.file.*;
public class TeachRepro {
    public static void main(String[] args) throws Exception {
        NLPProcessor nlp = new NLPProcessor();
        KnowledgeBase kb = new KnowledgeBase(nlp, Path.of("data/faqs.txt"));
        kb.load();
        ChatEngine engine = new ChatEngine(kb, Path.of("data/unanswered_test.txt"));

        String q = "Do you offer a free trial?";
        String a = "Yes, we offer a 14-day free trial with no credit card required.";
        kb.teach("Billing", q, java.util.List.of("free","trial","demo","try"), a);

        System.out.println("Reply 1 (exact same question): " + engine.respond(q));
        System.out.println("Reply 2 (lowercase): " + engine.respond(q.toLowerCase()));
        System.out.println("Reply 3 (paraphrase): " + engine.respond("Is there a free trial available?"));
    }
}
