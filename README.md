# AI Chatbot – Java NLP

A Java-based Artificial Intelligence Chatbot designed for interactive and real-time communication. The chatbot uses Natural Language Processing (NLP) techniques and rule-based logic to understand user queries and provide appropriate responses.

## Features
🤖 AI-based conversational chatbot
🧠 Natural Language Processing (NLP)
💬 Rule-based response generation
📚 Frequently Asked Questions (FAQ) support
🖥️ Interactive Java GUI
⚡ Real-time user interaction
🔄 Continuous conversation support

## Project structure

```
chatbot/
├── data/
│   └── faqs.txt          # trained Q&A knowledge base (pipe-delimited)
├── src/
│   ├── FAQEntry.java      # one trained fact: category, question, keywords, answer
│   ├── NLPProcessor.java  # tokenize / stopwords / stem / vectorize / similarity
│   ├── KnowledgeBase.java # loads FAQs, nearest-neighbor matching, teach()
│   ├── ChatEngine.java    # rule-based small talk + FAQ matching + logging
│   ├── ChatGUI.java       # Swing chat window + Teach dialog
│   └── Main.java          # entry point (GUI or --console)
└── README.md
```

## Requirements

- JDK 17 or later (uses `record`, `var`, text blocks-compatible syntax).
- No external libraries — everything is plain `java.*` / `javax.swing.*`.

## Build & run

From the `chatbot/` directory:

```bash
# Compile
javac -d out src/*.java

# Run with the GUI (default when a display is available)
java -cp out Main

# Run in the terminal instead (also used automatically if headless)
java -cp out Main --console
```

The knowledge base path is resolved relative to the working directory
(`data/faqs.txt`), so always run `java` from inside `chatbot/`.

## Extending the knowledge base

Two ways to add new answers:

1. **At runtime (recommended):** click **Teach** in the GUI, fill in the
   question, comma-separated keywords, category, and answer. It's
   immediately usable in the same session and saved to `data/faqs.txt`.
2. **By hand:** add a new line to `data/faqs.txt` using the format:

   ```
   Category|Question text?|keyword1,keyword2,keyword3|The answer text.
   ```

   Lines starting with `#` are treated as comments.

## Sample session

```
SupportBot: Hi! Ask me about accounts, billing, shipping, or technical issues.
You: How do I reset my password?
SupportBot: Click "Forgot Password" on the login page, enter your registered
            email, and follow the link we send you to reset it.
You: How long does delivery take?
SupportBot: Standard shipping takes 3-5 business days; express shipping
            takes 1-2 business days.
You: thanks!
SupportBot: You're welcome!
```
## Author
"Abhishek Patel"

This project is created for educational and academic purposes.
"# AI-Chatbot-Java" 
