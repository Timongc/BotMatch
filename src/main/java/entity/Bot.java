package entity;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

import com.openai.models.responses.*;
import config.ApiKey;
import config.Timetable;
import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;

import com.openai.models.responses.StructuredResponse;
import com.openai.models.responses.Response;
import com.openai.models.responses.ResponseCreateParams;
import com.openai.models.responses.StructuredResponseCreateParams;

public class Bot {

    private Long id;

    private final String name;

    private Integer motivation;

    // elo-rating, replaces old list of beauty-parameters. Changes after every evaluation (see updateElo)
    private volatile int elo;
    public static final int ELO_K_FACTOR = 32;
    // bot likes candidate if candidate's elo is not lower than idealCandidateElo.
    // At start (and after every match) ideal is equal to own elo, without matches it falls through app-time,
    // so even bots with small elo get matches eventually
    private volatile int idealCandidateElo;
    public static final int IDEAL_ELO_DECAY_PER_HOUR = 30;
    public static final int MIN_IDEAL_ELO = 0;
    // last app-time (minutes) bot saw, to count how much time passed without matches. -1 - not seen yet
    public volatile long lastSeenAppMinutes = -1;
    private static final Object eloLock = new Object();

    private final List<MatchRequest> receivedRequests;

    private String summaryPersonality;

    public final HashMap<List<String>, String> timetable;

    // fields below are written by both bots of the chat (from different threads), so they are volatile
    public volatile Boolean foundMatch = false;
    public volatile Bot matchedBot;
    public static final int minMessagesForOneBot = 3;
    public static final int maxMessagesForOneBot = 5;
    // how many messages each bot writes in current chat (random in [min, max], the same for both bots)
    public volatile int messagesLimit = minMessagesForOneBot;
    public volatile int wroteMessages = 0;
    public final AtomicBoolean turnToTextOverRead = new AtomicBoolean(false);
    // tick when bot got its turn: bot answers not earlier than next tick (one message per tick)
    public volatile long turnReceivedAtTick = -1;
    public volatile List<List<String>> chatHistory;
    // decision after chat is over: ACCEPT - start dating, REJECT - stop talking
    public volatile Decision chatDecision;

    // bots this bot stopped talking with. They never match again
    public final Set<Bot> blockedBots = ConcurrentHashMap.newKeySet();

    public volatile Boolean isDating = false;

    public Bot(String name, int elo, String summaryPersonality) {
        this.name = name;
        this.elo = elo;
        this.idealCandidateElo = elo;
        this.timetable = Timetable.defaultTimetable();
        this.receivedRequests = new CopyOnWriteArrayList<>();
        this.summaryPersonality = summaryPersonality;
    }
    public Bot(String name, int elo, String summaryPersonality, HashMap<List<String>, String> timetable) {
        this.name = name;
        this.elo = elo;
        this.idealCandidateElo = elo;
        this.timetable = timetable;
        this.receivedRequests = new CopyOnWriteArrayList<>();
        this.summaryPersonality = summaryPersonality;
    }

    //the same as acceptedBeautyOfCandidate-function for now
    public boolean analyzeBeautyWhetherSendRequest(Bot candidate) {
        return candidate.getElo() >= this.getIdealCandidateElo();
    }

    public boolean acceptedBeautyOfCandidate(Bot candidate) {
        return candidate.getElo() >= this.getIdealCandidateElo();
    }

    public int getIdealCandidateElo() {
        return idealCandidateElo;
    }

    // app-time passed without matches - bot becomes less picky
    public void decayIdealCandidateElo(int appMinutesPassed) {
        int decay = appMinutesPassed * IDEAL_ELO_DECAY_PER_HOUR / 60;
        idealCandidateElo = Math.max(MIN_IDEAL_ELO, idealCandidateElo - decay);
    }

    // bot got a match - it is back to looking for someone at least as good as itself
    public void resetIdealCandidateElo() {
        idealCandidateElo = elo;
        lastSeenAppMinutes = -1;
    }

    /**
     * Every evaluation (sending/not sending request, accepting/rejecting request) is an elo-"game"
     * between evaluator and evaluated bot: evaluated bot wins if it was liked and loses if it wasn't.
     * So bots that are rejected often lose elo and become less picky, and bots that are liked often gain elo.
     */
    public static void updateElo(Bot evaluator, Bot evaluated, boolean evaluatedWasLiked) {
        synchronized (eloLock) {
            double expectedEvaluated = 1.0d / (1.0d + Math.pow(10, (evaluator.elo - evaluated.elo) / 400.0d));
            double scoreEvaluated = evaluatedWasLiked ? 1.0d : 0.0d;
            int change = (int) Math.round(ELO_K_FACTOR * (scoreEvaluated - expectedEvaluated));

            evaluated.elo += change;
            evaluator.elo -= change;
        }
    }

    // bot is free to start new chat with candidate
    public boolean isAvailableFor(Bot candidate) {
        return candidate != this
                && !this.isDating
                && !candidate.isDating
                && !this.blockedBots.contains(candidate)
                && !candidate.blockedBots.contains(this);
    }

    public MatchRequest sendRequest(Bot recipient) {
        MatchRequest request = new MatchRequest();
        request.sender = this;
        request.recipient = recipient;
        request.requestStatus = MatchRequestStatus.SENT;

        return request;
    }



    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Integer getMotivation() {
        return motivation;
    }

    public void setMotivation(Integer motivation) {
        this.motivation = motivation;
    }

    public int getElo() {
        return elo;
    }

    public String getSummaryPersonality() {
        return summaryPersonality;
    }

    public void setSummaryPersonality(String summaryPersonality) {
        this.summaryPersonality = summaryPersonality;
    }

    public void addRequest(MatchRequest request) {
        receivedRequests.addFirst(request);
    }

    public List<MatchRequest> getAllReceivedRequests() {
        return receivedRequests;
    }

    public List<MatchRequest> getReceivedRequestsWithSentStatus() {
        return receivedRequests
                .stream()
                .filter(r -> r.requestStatus.equals(MatchRequestStatus.SENT))
                .toList();
    }

    @Override
    public String toString() {
        return this.getName() + "(" + elo + ")";
    }

    // returns -1 if there is no available candidate (everyone else is blocked or dating)
    public int findCandidate(List<Bot> bots) {
        List<Integer> availableIndexes = new ArrayList<>();
        for (int i = 0; i < bots.size(); i++) {
            if (isAvailableFor(bots.get(i))) {
                availableIndexes.add(i);
            }
        }
        if (availableIndexes.isEmpty()) {
            return -1;
        }

        return availableIndexes.get(new Random().nextInt(availableIndexes.size()));
    }

    public String getGeneratedHashForNameLabel() {
        return this.getName() + "_name";
    }
    public static String getGeneratedHashForIndexedActionLabel(String name, int i) {
        return name + "_action_" + i;
    }
    public static String getGeneratedHashForIndexedNotificationLabel(String name, int i) {
        return name + "_notification_" + i;
    }


    /**
     * instructions - who the bot is (system prompt, see aiApiInstructions), requestText - chat and task.
     */
    public List<String> generateResponseToTheText(String instructions, String requestText) {
        OpenAIClient client = OpenAIOkHttpClient.builder().apiKey(ApiKey.getApiKey()).build();

        ResponseCreateParams params = ResponseCreateParams.builder()
                .model("gpt-4.1-mini") //gpt-6.2-astra
                .instructions(instructions)
                .input(requestText)
                .build();

        Response response = client.responses().create(params);
        return response.output().stream()
                .flatMap(item -> item.message().stream())
                .flatMap(message -> message.content().stream())
                .flatMap(content -> content.outputText().stream())
                .map(ResponseOutputText::text)
                .map(this::cleanMessage)
                .toList();
    }
    public Decision generateAcceptance(String instructions, String requestText) {

        OpenAIClient client = OpenAIOkHttpClient.builder()
                .apiKey(ApiKey.getApiKey())
                .build();

        StructuredResponseCreateParams<AIResponse> params =
                ResponseCreateParams.builder()
                        .model("gpt-4.1-mini")
                        .instructions(instructions)
                        .input(requestText)
                        .text(AIResponse.class)
                        .build();

        StructuredResponse<AIResponse> response =
                client.responses().create(params);

        return response.output().stream()
                .flatMap(item -> item.message().stream())
                .flatMap(message -> message.content().stream())
                .flatMap(content -> content.outputText().stream())
                .map(output -> output.decision)
                .findFirst()
                .orElseThrow();
    }

    /**
     * System prompt: AI plays the bot, with bot's personality, and knows partner's profile.
     */
    public static String aiApiInstructions(Bot bot, Bot partner) {
        return aiApiRequestPersonalities(bot, partner)
                + System.lineSeparator()
                + aiApiRequestRules(bot);
    }

    public static String aiApiRequestPersonalities(Bot bot, Bot partner) {
        return String.format("""
                You are %1$s, a real person on a dating platform, looking for a boyfriend or girlfriend.
                Who you are:
                %2$s

                Profile of %3$s, the person you are talking with:
                %4$s
                """,
                bot.getName(),
                bot.getSummaryPersonality().strip(),
                partner.getName(),
                partner.getSummaryPersonality().strip());
    }
    public static String aiApiRequestRules(Bot bot) {
        return String.format("""
                Rules:
                - Stay in character: text exactly like %1$s would - with %1$s's age, interests, job, money situation and mood.
                - Talk about your own life and interests when it fits, react to what the other person says.
                - Your interest in the other person depends on whether their personality suits you. You don't have to like everyone.
                - Speak naturally, like a human texting. Never say that you are an AI or a bot.
                - Keep messages very short and simple, maximum 7 words.
                - Write only the text of your message, without your name or quotes.""",
                bot.getName());
    }

    // AI sometimes answers like "Jake: hi" or "\"hi\"" - only text of message is needed
    private String cleanMessage(String text) {
        String cleaned = text.strip();
        if (cleaned.startsWith(getName() + ":")) {
            cleaned = cleaned.substring(getName().length() + 1).strip();
        }
        if (cleaned.length() >= 2 && cleaned.startsWith("\"") && cleaned.endsWith("\"")) {
            cleaned = cleaned.substring(1, cleaned.length() - 1).strip();
        }
        return cleaned;
    }

    public String getNamedChatHistory() {
        StringBuilder dialogue = new StringBuilder();

        for (int i = 1; i < chatHistory.size(); i++) {
            dialogue.append(chatHistory.get(i).get(0))
                    .append(": ")
                    .append(chatHistory.get(i).get(1))
                    .append(System.lineSeparator());
        }

        return dialogue.toString();
    }

    // system prompt of current chat, saved as first element of chat history
    public String chatInstructionsForAi() {
        return chatHistory.get(0).get(1);
    }

    // request for ai: dialogue so far + task (who the bot is, is in chatInstructionsForAi)
    public String chatPromptForAi(String task) {
        return "Chat so far:"
                + System.lineSeparator()
                + getNamedChatHistory()
                + System.lineSeparator()
                + task;
    }

    // clears everything about current chat (after chat is finished with stopping talking)
    public void resetChat() {
        matchedBot = null;
        chatHistory = null;
        chatDecision = null;
        wroteMessages = 0;
        messagesLimit = minMessagesForOneBot;
        turnToTextOverRead.set(false);
    }

    public String addInitialChatHistory(Bot partner) {
        String initialChatHistory = aiApiInstructions(this, partner);

        chatHistory = new ArrayList<>();
        System.out.println("initial chat is ready in f");
        chatHistory.add(List.of(this.getName(), initialChatHistory));

        return initialChatHistory;
    }
}
