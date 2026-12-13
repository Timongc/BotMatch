package entity;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;

import com.openai.models.responses.*;
import config.ApiKey;
import config.Timetable;
import org.apache.commons.lang3.StringUtils;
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

    private final List<Integer> beauty;

    private List<MatchRequest> receivedRequests;

    private String summaryPersonality;

    public Boolean sendingRequestOverChecking = true;

    public final HashMap<List<String>, String> timetable;

    public Boolean foundMatch = false;
    public Bot matchedBot;
    public static final int messageForOneBot = 3;
    public int wroteMessages = 0;
    public AtomicBoolean turnToTextOverRead;
    public List<List<String>> chatHistory;

    public Boolean isDating = false;

    public Bot(String name, List<Integer> beauty, String summaryPersonality) {
        this.name = name;
        this.beauty = beauty;
        this.timetable = Timetable.defaultTimetable();
        this.receivedRequests = new LinkedList<>();
        this.summaryPersonality = summaryPersonality;
    }
    public Bot(String name, List<Integer> beauty, String summaryPersonality, HashMap<List<String>, String> timetable) {
        this.name = name;
        this.beauty = beauty;
        this.timetable = timetable;
        this.receivedRequests = new LinkedList<>();
        this.summaryPersonality = summaryPersonality;
    }

    //the same as acceptedBeautyOfCandidate-function for now
    public boolean analyzeBeautyWhetherSendRequest(Bot candidate) {
        int candidateBeautySummary = candidate.getBeauty().stream().mapToInt(Integer::intValue).sum();

        if (candidateBeautySummary >= 0.8d * this.getBeauty().stream().mapToInt(Integer::intValue).sum()) {
            return true;
        }
        else {
            return false;
        }
    }

    public boolean acceptedBeautyOfCandidate(Bot candidate) {
        int candidateBeautySummary = candidate.getBeauty().stream().mapToInt(Integer::intValue).sum();

        return candidateBeautySummary >= 0.8d * this.getBeauty().stream().mapToInt(Integer::intValue).sum();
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

    public List<Integer> getBeauty() {
        return beauty;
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
        return this.getName() + "(" + StringUtils.join(beauty, ' ') + ")";
    }

    public int findCandidate(List<Bot> bots) {
        int candidateIndex;
        do {
            candidateIndex = new Random().nextInt(bots.size());
        } while (candidateIndex == bots.indexOf(this));

        return candidateIndex;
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


    public List<String> generateResponseToTheText(String requestText) {
        OpenAIClient client = OpenAIOkHttpClient.builder().apiKey(ApiKey.getApiKey()).build();

        ResponseCreateParams params =
                ResponseCreateParams.builder().input(requestText).model("gpt-4.1-mini").build(); //gpt-6.2-astra

        Response response = client.responses().create(params);
        return response.output().stream()
                .flatMap(item -> item.message().stream())
                .flatMap(message -> message.content().stream())
                .flatMap(content -> content.outputText().stream())
                .map(ResponseOutputText::text)
                .toList();
    }
    public Decision generateAcceptance(String requestText) {

        OpenAIClient client = OpenAIOkHttpClient.builder()
                .apiKey(ApiKey.getApiKey())
                .build();

        StructuredResponseCreateParams<AIResponse> params =
                ResponseCreateParams.builder()
                        .model("gpt-4.1-mini")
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

    public static String aiApiRequestPersonalities(String botPersonality, String candidatePersonality) {
        return String.format("""
                Your personality: %s.
                Person's personality: %s.""",
                botPersonality,
                candidatePersonality);
    }
    public static String aiApiRequestRules() {
        return """
                Rules:
                - You are on a dating platform to find a boyfriend or girlfriend.
                - Speak naturally, like a human.
                - Keep responses very short and simple, maximum 7 words.""";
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

    public String addInitialChatHistory(String botPersonality, String candidatePersonality) {
        String initialChatHistory = aiApiRequestRules()
                                    + System.lineSeparator()
                                    + aiApiRequestPersonalities(botPersonality, candidatePersonality);

        chatHistory = new ArrayList<>();
        System.out.println("initial chat is ready in f");
        chatHistory.add(List.of(this.getName(), initialChatHistory));

        return initialChatHistory;
    }
}
