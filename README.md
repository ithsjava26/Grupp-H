# Grupp-H: NoSQL-sökning i CLI

Ett Java-program i terminalen som importerar `.txt`- och `.md`-filer till MongoDB och kan söka i dem på två sätt: med ord (fulltextsökning) och med betydelse (vektorsökning). Redis används för cache, räknare och sökhistorik.

## Krav

- JDK 27
- Maven
- Docker (för MongoDB och Redis)
- En API-nyckel från [OpenRouter](https://openrouter.ai), med krediter på kontot (embedding-modellen kostar en liten summa)

## Starta databaserna

```bash
docker compose up -d
```

Det startar MongoDB på port `27017` och Redis på port `6379`.

## Miljövariabler

| Variabel | Standardvärde | Beskrivning |
|---|---|---|
| `OPENROUTER_API_KEY` | (krävs) | Nyckel för att skapa embeddings |
| `MONGODB_URL` | `mongodb://localhost:27017/?directConnection=true` | Adress till MongoDB |
| `REDIS_HOST` | `localhost` | Adress till Redis |
| `REDIS_PORT` | `6379` | Port till Redis |

Lägg in `OPENROUTER_API_KEY` i IntelliJ innan du startar programmet: **Edit Configurations → Main → Environment variables**.

## Bygga och testa

```bash
mvn compile
mvn test
```

Starta programmet genom att köra klassen `grupp_h.Main` (i IntelliJ: högerklicka på `Main.java` och välj **Run**).

## Kommandon

| Kommando | Beskrivning |
|---|---|
| `import <sökväg>` | Importerar en fil eller alla `.txt`/`.md`-filer i en mapp |
| `search <ord>` | Fulltextsökning, ger de 5 bästa träffarna |
| `vsearch <fråga>` | Vektorsökning (betydelse), ger de 5 bästa träffarna |
| `history` | Visar de senaste 15 sökningarna |
| `stats` | Visar räknare från Redis (sökningar, cache-träffar, cache-missar, importerade chunks) |
| `help` | Visar kommandolistan |
| `exit` | Avslutar programmet |

## Så fungerar det

**Import.** Varje fil läses, delas i chunks på 1500 tecken med 200 tecken överlapp (ca 13 %). Chunks klipps vid mellanslag, så att inga ord delas. Varje chunk får en embedding från OpenRouter-modellen `openai/text-embedding-3-small`. Filen sparas i collectionen `documents` och chunks i `chunks`. En fil som inte har ändrats sedan förra importen hoppas över (jämförelse med SHA-256-hash). En ändrad fil ersätter sina gamla chunks.

**Fulltextsökning (`search`).** Använder ett textindex i MongoDB på fältet `content` i `documents`. Visar en förhandsvisning runt det sökta ordet.

**Vektorsökning (`vsearch`).** Frågan får en embedding, och den jämförs med alla chunks med cosinuslikhet. Resultaten sorteras från högst till lägst likhet.

**Redis.**
- Cache för sökresultat och embeddings, med livslängd 300 sekunder.
- Räknare för `stats` (`stats:searches:total`, `stats:cache:hits`, `stats:cache:misses`, `stats:chunks:imported`).
- Historik i listan `recent:queries`, högst 15 poster.

## Motivering av chunk-storlek och överlapp

Vi valde 1500 tecken per chunk och 200 tecken överlapp.

- **Storleken:** Uppgiften föreslår 300–500 tokens per chunk, och 1500 tecken är ungefär 350–400 tokens. Det är långt under gränsen för `text-embedding-3-small`, som är cirka 8000 tokens.
- **Dokumenten:** Testdatan är filmhandlingar, oftast runt 600 tecken och som längst cirka 1800. Nästan alla handlingar är kortare än en chunk, och varje chunk innehåller bara ungefär två filmer. Då finns sammanhanget kvar, och träffarna blir ändå tillräckligt exakta.
- **Överlappet:** 200 tecken är cirka 13 %, ungefär en till två meningar. Om en handling delas mellan två chunks följer en del av sammanhanget med till nästa.

## Val av embedding-modell

Vi använder `text-embedding-3-small` via OpenRouter. Vi testade också två gratismodeller, men den ena låg nere och den andra svarade inte inom 60 sekunder, så vi behöll betalmodellen. Den kostar cirka 0,02 dollar per miljon tokens. Hela testdatan kostar mindre än ett öre att importera.

## Tester

Testerna använder JUnit 5 och kräver varken databas eller API-nyckel:

- `ChunkerTest`: delning i chunks, överlapp, att inga ord klipps
- `SimilarityCalculatorTest`: cosinuslikhet
- `VectorSearchServiceTest`: sortering, gräns och ogiltiga indata
- `DocumentReaderTest`: inläsning av filer, filtyper, tomma filer och hash

## Projektstruktur

```
src/main/java/grupp_h/
├── Main.java          startpunkt
├── cli/               kommandon (CliApp)
├── cache/             Redis (RedisCacheService)
├── database/          MongoDB (DocumentRepository, ChunkRepository, MongodbConnection)
├── embedding/         OpenRouter och embeddings
├── importer/          läsning av filer (DocumentReader)
├── model/             datamodeller (Chunk, TextDocument, SearchResult, FullTextResult)
└── search/            chunker, cosinuslikhet, vektor- och fulltextsökning
```