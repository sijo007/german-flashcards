# German Flashcards

A small app for learning A1/A2 German. A local AI model suggests cards, automatic checks reject
incomplete ones, and I review each card before I practise it.

I built this with Claude's help: Claude wrote the first version of the code. The AI **inside** the app
is gemma3:4b, which runs on my own computer through Ollama.

## How it works

1. Enter a topic and a level. The model returns cards as JSON.
2. `CardValidator` rejects incomplete cards, nouns without an article or plural, and other simple errors.
   Duplicates are rejected too.
3. I check every remaining card. I can correct it, approve it or reject it.
4. `LeitnerScheduler` repeats cards: a right answer moves a card up a box, a wrong one sends it back to box 1.

Sample cards let the app work when the model is not running.

## Does the AI work consistently?

No. I asked gemma3:4b for 30 words, three times each, and compared the answers with
[a word list](src/main/resources/evaluation/words.csv).

| Version | Article | Plural | Meaning | Fully correct in all 3 runs |
|---|---|---|---|---|
| 1. Fields in random order | 88% | 92% | 84% | 63% |
| 2. Fixed order, article limited to der/die/das | 72% | 89% | 97% | 63% |
| 3. Fixed order, article not limited (current) | 72% | 87% | 97% | 63% |

- **Version 1** used Java's `Map.of`, which has no fixed order. The model filled the fields in that order,
  and the cards for all three verbs came back empty.
- **Fixing the order** made the meanings better and the articles worse. I do not know why.
- **Limiting the article** was not the cause: removing the limit changed nothing.
- In version 3, 25 wrong answers passed the automatic checks, for example *der Buch* instead of *das Buch*.
  The checks cannot know a word's gender. That is why every card needs a person and a dictionary.

Limits of this test: the list is short, it was also used while improving the app, and a correct meaning
that is missing from the list counts as wrong. Full results of the current version:
[docs/evaluation.md](docs/evaluation.md).

## Run it

Needs Java 21, Maven and [Ollama](https://ollama.com).

```bash
ollama pull gemma3:4b
mvn package
java -jar target/german-flashcards-0.1.0.jar
```

Open http://127.0.0.1:8080. Only your own computer can reach it. Cards are saved in `data/cards.json`.

Run the tests, which need no AI:

```bash
mvn test
```

Run the evaluation, which takes about four minutes on an M4 Mac:

```bash
java -jar target/german-flashcards-0.1.0.jar --evaluate=true --spring.main.web-application-type=none
```
