import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * A simple, dependency-free Swing GUI for real-time interaction with the
 * ChatEngine. Includes a "Teach" dialog so a user can extend the bot's
 * knowledge base at runtime without touching code.
 */
public class ChatGUI extends JFrame {

    private final ChatEngine engine;
    private final JTextPane chatPane;
    private final StyledDocument doc;
    private final JTextField inputField;

    private static final Color BG = new Color(245, 246, 248);
    private static final Color USER_BUBBLE = new Color(0, 122, 255);
    private static final Color BOT_BUBBLE = new Color(229, 229, 234);
    private static final Color USER_TEXT = Color.WHITE;
    private static final Color BOT_TEXT = new Color(28, 28, 30);

    public ChatGUI(ChatEngine engine) {
        super("SupportBot — Java AI Chatbot");
        this.engine = engine;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(560, 720);
        setMinimumSize(new Dimension(420, 480));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout());

        // ---- Header ----
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(28, 28, 30));
        header.setBorder(new EmptyBorder(14, 18, 14, 18));
        JLabel title = new JLabel("SupportBot");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        JLabel subtitle = new JLabel(engine.getKnowledgeBase().size() + " trained answers · rule-based + NLP matching");
        subtitle.setForeground(new Color(174, 174, 178));
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 11));
        JPanel titleBox = new JPanel(new GridLayout(2, 1));
        titleBox.setOpaque(false);
        titleBox.add(title);
        titleBox.add(subtitle);
        header.add(titleBox, BorderLayout.WEST);

        JButton teachBtn = new JButton("Teach");
        styleHeaderButton(teachBtn);
        teachBtn.addActionListener(e -> openTeachDialog());
        header.add(teachBtn, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);

        // ---- Chat area ----
        chatPane = new JTextPane();
        chatPane.setEditable(false);
        chatPane.setBackground(BG);
        chatPane.setBorder(new EmptyBorder(12, 12, 12, 12));
        doc = chatPane.getStyledDocument();

        JScrollPane scrollPane = new JScrollPane(chatPane,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(null);
        add(scrollPane, BorderLayout.CENTER);

        // ---- Input row ----
        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setBorder(new EmptyBorder(10, 12, 12, 12));
        inputRow.setBackground(BG);

        inputField = new JTextField();
        inputField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        inputField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 210, 214), 1, true),
                new EmptyBorder(8, 12, 8, 12)));

        JButton sendBtn = new JButton("Send");
        sendBtn.setBackground(USER_BUBBLE);
        sendBtn.setForeground(Color.WHITE);
        sendBtn.setFocusPainted(false);
        sendBtn.setFont(new Font("SansSerif", Font.BOLD, 13));

        ActionListener sendAction = e -> handleSend();
        sendBtn.addActionListener(sendAction);
        inputField.addActionListener(sendAction);

        inputRow.add(inputField, BorderLayout.CENTER);
        inputRow.add(sendBtn, BorderLayout.EAST);
        add(inputRow, BorderLayout.SOUTH);

        appendBotMessage("Hi! I'm SupportBot. Ask me about accounts, billing, shipping, or technical issues. " +
                "Type 'help' any time, or click Teach to add new answers.");
    }

    private void styleHeaderButton(JButton b) {
        b.setBackground(new Color(58, 58, 60));
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(new EmptyBorder(6, 14, 6, 14));
    }

    private void handleSend() {
        String text = inputField.getText().strip();
        if (text.isEmpty()) return;
        inputField.setText("");

        appendUserMessage(text);
        String reply = engine.respond(text);
        appendBotMessage(reply);
    }

    private void appendUserMessage(String text) {
        appendBubble(text, true);
    }

    private void appendBotMessage(String text) {
        appendBubble(text, false);
    }

    /** Renders one chat bubble as a styled paragraph in the transcript pane. */
    private void appendBubble(String text, boolean fromUser) {
        SimpleAttributeSet paragraph = new SimpleAttributeSet();
        StyleConstants.setAlignment(paragraph, fromUser ? StyleConstants.ALIGN_RIGHT : StyleConstants.ALIGN_LEFT);
        StyleConstants.setSpaceBelow(paragraph, 10f);

        SimpleAttributeSet label = new SimpleAttributeSet();
        StyleConstants.setForeground(label, new Color(142, 142, 147));
        StyleConstants.setFontSize(label, 10);
        StyleConstants.setBold(label, true);

        SimpleAttributeSet body = new SimpleAttributeSet();
        StyleConstants.setForeground(body, fromUser ? USER_TEXT : BOT_TEXT);
        StyleConstants.setFontSize(body, 14);
        StyleConstants.setBackground(body, fromUser ? USER_BUBBLE : BOT_BUBBLE);

        try {
            int start = doc.getLength();
            doc.insertString(doc.getLength(), (fromUser ? "You" : "SupportBot") + "\n", label);
            doc.insertString(doc.getLength(), " " + text + " \n\n", body);
            doc.setParagraphAttributes(start, doc.getLength() - start, paragraph, false);
        } catch (BadLocationException ignored) {
        }

        chatPane.setCaretPosition(doc.getLength());
    }

    /** Small modal dialog for teaching the bot a new question/answer pair. */
    private void openTeachDialog() {
        JTextField questionField = new JTextField();
        JTextField keywordsField = new JTextField();
        JTextField categoryField = new JTextField("General");
        JTextArea answerArea = new JTextArea(4, 20);
        answerArea.setLineWrap(true);
        answerArea.setWrapStyleWord(true);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0; c.gridy = 0; panel.add(new JLabel("Question:"), c);
        c.gridx = 1; c.weightx = 1; panel.add(questionField, c);

        c.gridx = 0; c.gridy = 1; c.weightx = 0; panel.add(new JLabel("Keywords (comma-sep):"), c);
        c.gridx = 1; c.weightx = 1; panel.add(keywordsField, c);

        c.gridx = 0; c.gridy = 2; c.weightx = 0; panel.add(new JLabel("Category:"), c);
        c.gridx = 1; c.weightx = 1; panel.add(categoryField, c);

        c.gridx = 0; c.gridy = 3; c.weightx = 0; c.anchor = GridBagConstraints.NORTH;
        panel.add(new JLabel("Answer:"), c);
        c.gridx = 1; c.weightx = 1; panel.add(new JScrollPane(answerArea), c);

        int result = JOptionPane.showConfirmDialog(this, panel, "Teach SupportBot a new answer",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String question = questionField.getText().strip();
            String answer = answerArea.getText().strip();
            if (question.isEmpty() || answer.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Question and answer are both required.",
                        "Missing information", JOptionPane.WARNING_MESSAGE);
                return;
            }
            List<String> keywords = Arrays.stream(keywordsField.getText().split(","))
                    .map(String::strip).filter(s -> !s.isEmpty()).toList();
            try {
                engine.getKnowledgeBase().teach(categoryField.getText(), question, keywords, answer);
                appendBotMessage("Got it — I've learned a new answer for: \"" + question + "\"");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Could not save the new answer: " + ex.getMessage(),
                        "Save failed", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}
