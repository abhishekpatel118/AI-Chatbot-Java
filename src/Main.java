import javax.swing.*;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;

/**
 * Entry point for the AI Chatbot task.
 *
 * Usage:
 *   java -cp out Main                 -> launches the Swing GUI
 *   java -cp out Main --console       -> forces the console interface
 *
 * The GUI is used automatically unless the environment is headless (no
 * display available), in which case a console chat loop takes over so the
 * bot can still be demoed/tested from a terminal or CI environment.
 */
public class Main {

    public static void main(String[] args) throws IOException {
        Path dataFile = Path.of("data", "faqs.txt");
        Path unansweredLog = Path.of("data", "unanswered.txt");

        NLPProcessor nlp = new NLPProcessor();
        KnowledgeBase kb = new KnowledgeBase(nlp, dataFile);
        kb.load();

        ChatEngine engine = new ChatEngine(kb, unansweredLog);

        boolean forceConsole = args.length > 0 && args[0].equalsIgnoreCase("--console");

        if (!forceConsole && !GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeLater(() -> new ChatGUI(engine).setVisible(true));
        } else {
            runConsole(engine);
        }
    }

    /** Simple terminal chat loop, used as a fallback when no display is available. */
    private static void runConsole(ChatEngine engine) {
        System.out.println("=== SupportBot (console mode) ===");
        System.out.println("Trained answers loaded: " + engine.getKnowledgeBase().size());
        System.out.println("Type 'exit' or 'quit' to end the conversation.\n");
        System.out.println("SupportBot: Hi! Ask me about accounts, billing, shipping, or technical issues.");

        try (Scanner scanner = new Scanner(System.in)) {
            while (true) {
                System.out.print("You: ");
                if (!scanner.hasNextLine()) break;
                String line = scanner.nextLine();
                if (line.strip().equalsIgnoreCase("exit") || line.strip().equalsIgnoreCase("quit")) {
                    System.out.println("SupportBot: Goodbye!");
                    break;
                }
                String reply = engine.respond(line);
                System.out.println("SupportBot: " + reply);
            }
        }
    }
}
