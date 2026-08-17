# SupportBot — Java AI Chatbot

A self-contained, dependency-free Java chatbot that answers frequently
asked questions using a small NLP pipeline, blends in rule-based small
talk, and can be "taught" new answers live from its GUI.

## Features

- **NLP preprocessing** — tokenization, stopword removal, and a light
  suffix-stripping stemmer (`NLPProcessor.java`) so "shipping", "ships",
  and "shipped" are treated as the same concept.
- **ML-style matching** — each FAQ is stored as a term-frequency vector.
  User input is vectorized the same way and matched with **cosine
  similarity** blended with **Jaccard keyword overlap**
  (`KnowledgeBase.java`). This is a nearest-neighbor / bag-of-words
  classifier, a standard lightweight approach for FAQ bots.
- **Rule-based layer** — regex-driven handling of greetings, farewells,
  thanks, and "who are you" / "how are you" small talk
  (`ChatEngine.java`), which is faster and more reliable than
  statistical matching for these fixed patterns.
- **Trainable knowledge base** — `data/faqs.txt` holds every Q&A pair.
  New answers taught through the GUI's **Teach** dialog are added to
  memory immediately and appended to that file, so the bot keeps the
  knowledge across restarts.
- **Unanswered-question logging** — anything the bot can't confidently
  match is logged to `data/unanswered.txt`, giving you a ready-made
  worklist of what to teach it next.
- **Real-time GUI** — a Swing chat window with message bubbles
  (`ChatGUI.java`). A console fallback (`Main.java --console`) is
  included for headless/CI environments.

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

## How matching works (design notes)

1. User text and every FAQ's `question + keywords` are run through the
   same pipeline: lowercase → tokenize → drop stopwords → stem.
2. Each side becomes a term-frequency vector.
3. Similarity = `0.7 × cosine(query, faq) + 0.3 × jaccard(query, faq)`.
   Cosine rewards matching term emphasis; Jaccard rewards raw keyword
   overlap regardless of sentence length — blending them makes the
   matcher forgiving of both short keyword-style queries and full
   natural-language questions.
4. If the best score is below `KnowledgeBase.CONFIDENCE_THRESHOLD`
   (0.32), the bot admits it doesn't know, logs the question, and
   optionally suggests the closest FAQ as a "Did you mean...?" hint.

This keeps the whole system transparent and debuggable (you can always
see exactly why a given answer was chosen) while still generalizing
beyond exact string matches — e.g. "How can I get my money back?"
correctly matches the refund FAQ even though it shares no exact phrase
with the trained question "How do I get a refund?".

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
"# AI-Chatbot-Java" 
