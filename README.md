# BotMatch

A dating-app simulation where AI bots look for a match. Every bot has its own personality, elo rating and
online schedule. Bots send match-requests to each other and chat, written by the OpenAI API in character.
After 3–5 messages each, they either **start dating** or **block each other** and go back to searching.

You can stop time, rewind it to see exactly how the app looked at any earlier moment, and read every chat
as a messenger.

---

## What you need

| | |
|---|---|
| **Java 21** (or newer) | e.g. [Eclipse Temurin 21](https://adoptium.net/) |
| **Maven** | built into IntelliJ IDEA; for the terminal: [maven.apache.org](https://maven.apache.org/download.cgi) |
| **OpenAI API key** | create one at [platform.openai.com/api-keys](https://platform.openai.com/api-keys) (the account needs a little credit, see [Costs](#costs)) |

Check Java in a terminal:

```bash
java -version
```

---

## 1. Get the project

```bash
git clone https://github.com/Timongc/BotMatch.git
```

```bash
cd BotMatch
```

## 2. Set your OpenAI API key

The app reads the key from the environment variable **`OPENAI_API_KEY`**. The key is never stored inside
the project, so it can't end up on GitHub by mistake. **Never commit your key or share it.**

**Windows (PowerShell)**, saved for good. Open a **new** terminal (and restart IntelliJ) afterwards:

```powershell
setx OPENAI_API_KEY "sk-...your key..."
```

**macOS / Linux**, saved for good. Use `~/.bashrc` instead of `~/.zshrc` if you use bash:

```bash
echo 'export OPENAI_API_KEY="sk-...your key..."' >> ~/.zshrc
```

```bash
source ~/.zshrc
```

**Only in IntelliJ** (if IntelliJ doesn't pick up the variable above). The key has to be in the **Maven
`javafx:run`** run configuration, because that's how the app is started (step 3):
1. Run `javafx:run` once from the Maven tool window (step 3). IntelliJ creates the run configuration
   *BotMatch [javafx:run]*.
2. *Run → Edit Configurations… → Maven → BotMatch [javafx:run]* → *Environment variables* →
   `OPENAI_API_KEY=sk-...your key...` → *OK*.
3. From now on start the app with this configuration (the green ▶ button at the top).

> Fallback: if the variable is not set, the app also looks for a text file with only the key in it at
> `../sensitiveDate/BotMatch/OpenAIApiKey.txt`, a folder **next to** the project folder, not inside it.

The start screen shows which key is used and where it comes from, e.g.
`Using OpenAI API key sk-pr...abcd from environment variable OPENAI_API_KEY`. If the key is missing, this line
is orange. **The environment variable wins over the file**, so if `OPENAI_API_KEY` is set to an old or wrong
key, the file is ignored.

## 3. Start the app

**From a terminal**, in the project folder:

```bash
mvn javafx:run
```

**From IntelliJ IDEA**
1. *File → Open…* → choose the `BotMatch` folder. IntelliJ loads it as a Maven project.
2. *File → Project Structure → Project → SDK* → choose Java 21.
3. Open the **Maven** tool window (right side) → *BotMatch → Plugins → javafx → javafx:run* (double-click).

---

## How to use it

### Start screen: choose bots
- **Start with default bots**: Jake, Lisa, Natan, Roze and Denis.
- **Create own bots**: 2 to 6 bots, each with:
  - **Name**: letters and digits, up to 10.
  - **Elo**: 0–3000, how attractive the bot is.
  - **Online**: when the bot opens the dating program, e.g. `12:00-12:30, 20:00-21:00`.
  - **Bio**: who the bot is (age, gender, job, hobbies, money…). The AI writes messages as this person.

  *Fill with default bots* loads the defaults so you can change them. *Edit selected* puts a bot back into
  the form; press *Add bot* again to save it.

### Main screen
Each bot shows its last 5 **actions** (top) and **notifications** (bottom).

| Button | What it does |
|---|---|
| **continue** | starts time. The app starts **stopped**, so press it first. |
| **stop** | freezes everything. No bot does anything; an AI answer that arrives meanwhile is shown after *continue*. |
| **−30m / +30m** | only while stopped: go back or forward in time and see exactly how the app looked then (not past the latest moment). |
| **chats** | opens a window with the chat of a chosen pair, e.g. `Jake - Lisa`. It follows stop and rewind too. |

The status line shows *running / stopped*, which bots time is waiting for (e.g. while the AI is writing),
and the latest moment while you're viewing the past.

### How bots behave
- One tick is 30 app-minutes. Time only moves on when every bot has finished its step, so it waits for AI answers.
- When a bot is online, it **first checks its match-requests**. It accepts the first one it likes, otherwise
  it looks at a random candidate and maybe sends a request with a first message.
- A bot likes someone whose elo is at least its **ideal candidate elo**. That ideal starts at the bot's own
  elo and **falls every hour without a match**, so even low-elo bots find someone eventually.
- In a chat each bot writes 3–5 messages, one per tick. Then both decide: both say yes → **dating**
  (that's the end for those two); otherwise they block each other and keep searching.

---

## Costs

The app uses the model `gpt-4.1-mini`, which is cheap. Every first message, chat message and final decision
is one short request, so a whole run with the default bots usually costs only a few cents.
You can set a spending limit at [platform.openai.com/settings/organization/limits](https://platform.openai.com/settings/organization/limits).

---

## Problems?

| Problem | Fix |
|---|---|
| Orange warning *"OpenAI API key not found"* | Set `OPENAI_API_KEY` (step 2), then **restart** the terminal or IntelliJ, because they read variables at start. |
| Bots show *"something went wrong: … 401 …"* / *"Incorrect API key"* | Compare the masked key on the start screen with your key on [platform.openai.com/api-keys](https://platform.openai.com/api-keys). If it's a different (old) key, `OPENAI_API_KEY` on your computer holds it: fix or remove it (see below). If it's the same key, it was revoked: create a new one. |
| *"… 429 …"* / *"insufficient_quota"* | No credit on the OpenAI account, or too many requests. Add credit or wait a bit. |
| Nothing happens after start | Press **continue**: the app starts stopped. |
| *"release version 21 not supported"* | Maven uses an older Java. Install Java 21 and set `JAVA_HOME` to it (IntelliJ: Project SDK = 21). |
| *"mvn is not recognized"* | Maven isn't installed. Start the app from IntelliJ instead (see step 3). |

### Check or remove `OPENAI_API_KEY`

Windows (PowerShell). Show the value, then remove it for good. Restart IntelliJ afterwards:

```powershell
echo $env:OPENAI_API_KEY
```

```powershell
[Environment]::SetEnvironmentVariable("OPENAI_API_KEY", $null, "User")
```

macOS / Linux: show it with `echo $OPENAI_API_KEY`, and remove the `export OPENAI_API_KEY=...` line from `~/.zshrc` or `~/.bashrc`.

In IntelliJ, also check *Run → Edit Configurations… → Environment variables*: a value there wins over everything.

## Tests

```bash
mvn test
```
