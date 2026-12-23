# FalaGasto

**Say what you spent, check it, save it.**

*"Ontem gastei quarenta e dois e cinquenta no mercado e vinte no uber"* becomes two expenses, with amount, date and category, waiting for your confirmation.

> **Live demo:** [falagasto-sable.vercel.app](https://falagasto-sable.vercel.app) · API docs: [Swagger](https://falagasto-api.onrender.com/swagger-ui.html)
> The free API instance sleeps when idle, so the first request can take a while.

**Stack:** Java 21 · Spring Boot 4 · Spring AI (Google Gemini) · PostgreSQL · Vue 3 + TypeScript + Tailwind CSS · Docker · GitHub Actions

![FalaGasto reviewing a sentence: the prices are highlighted and an amount that was never said is flagged](docs/review.png)

## The problem

Language models are good at understanding a sentence and occasionally wrong about a number. In an app about money, one invented zero is worse than no automation at all.

So the model never has the last word:

```mermaid
flowchart LR
    Voice[Audio or text] --> Model[Gemini<br/>transcript + typed expenses]
    Model --> Check[Deterministic checks<br/>in plain Java]
    Check --> Person[Person reviews<br/>and corrects]
    Person --> DB[(PostgreSQL)]
    Text[Text, when the model<br/>is off or out of quota] --> Rules[Rule-based extractor] --> Check
```

1. **The model suggests.** The recording goes to a multimodal model in one call, which returns the transcript and a list of typed expenses.
2. **Plain Java checks.** A parser for spoken Brazilian Portuguese ("doze e noventa", "mil e duzentos", "R$ 1.250,90") looks for each amount in the transcript. An amount nobody said, a future date or an invented category is flagged.
3. **The person decides.** Nothing is saved without a tap on *Salvar*.

## Design decisions

- **The domain has no framework in it.** Parsing, checking and drafting (`domain/`) are plain Java classes, tested without starting Spring. The model sits behind a small interface, `AiExtractor`.
- **It works without AI.** With no API key, or when the quota runs out, text goes through a rule-based extractor. Audio says clearly that it is unavailable.
- **The schema lets the model say "I don't know".** `amount` is nullable. When it was a required number, the model had no way to answer honestly about a purchase without a price.
- **Fail fast.** The Gemini SDK retries five times by default, which took 13 seconds against a simulated "quota exceeded" reply. Two attempts bring the fallback down to about one second.
- **Saving twice creates one expense.** The client chooses the id, so a double tap or a retry after a lost response returns the expense that already exists.
- **Money is `BigDecimal` and `NUMERIC`**, never floating point, on the server.
- **"Ontem" depends on where you are.** Dates are resolved in a configured time zone, not the server's.
- **Recordings are not kept** after the request, and provider errors are logged but never shown.

### Known limits

- There is no sign-up. A random id kept by the browser separates visitors: fine for a demo, not a replacement for authentication.
- For audio, the transcript comes from the same model as the amounts. The check catches the two disagreeing, not a word that was misheard in both. That is why the transcript is always shown.
- The rate limit lives in memory, so it assumes a single instance.

## Run it

**With Docker:**

```bash
docker compose up --build
```

This runs text only and needs no key. For voice, copy `.env.example` to `.env`, paste your Gemini key and start again.

Open http://localhost:5173. The API docs are at http://localhost:8080/swagger-ui.html.

**Without Docker** (Java 21, Maven and Node 22; uses an in-memory database):

```bash
cd api && mvn spring-boot:run
cd web && npm install && npm run dev
```

To turn voice on, set `AI_PROVIDER=google-genai` and `GEMINI_API_KEY` before starting the API. Keys are free at [Google AI Studio](https://aistudio.google.com/app/apikey).

## Tests

```bash
cd api && mvn test    # parsers, checks, model contract, HTTP API
cd web && npm test    # API client, review flow, formatting
```

CI runs the API tests on both H2 and PostgreSQL, builds the Docker image, and type-checks and builds the frontend.

## API

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/drafts/audio` | Recording (`multipart`, field `audio`) → transcript and drafts |
| `POST` | `/api/drafts/text` | `{ "text": "..." }` → drafts |
| `GET` | `/api/drafts/capabilities` | Whether voice is available |
| `GET` `POST` | `/api/expenses` | List a month (`?month=2026-12`), save an expense |
| `PUT` `DELETE` | `/api/expenses/{id}` | Edit, delete |
| `GET` | `/api/expenses/summary` | Total, previous month and totals per category |

Expense endpoints need an `X-Wallet-Id` header with a UUID. Errors follow [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457).

## Deploy on free tiers

| Part | Service | Settings |
|---|---|---|
| Frontend | Vercel | Root directory `web`; the API address is in `web/.env.production` |
| API | Render | `render.yaml` blueprint; asks for `DATABASE_URL` and `GEMINI_API_KEY` |
| Database | Neon | Paste its connection string, unchanged, as `DATABASE_URL` |

## Next

- [ ] Evaluation set: 50 recorded sentences with the expected expenses, and the accuracy published here
- [ ] Sign-in
- [ ] Monthly budget per category
- [ ] CSV export

## License

MIT
