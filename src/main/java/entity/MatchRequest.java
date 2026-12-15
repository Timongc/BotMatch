package entity;

public class MatchRequest {

    public Long matchId;
    public MatchRequestStatus requestStatus;

    public Bot sender;

    public Bot recipient;

    // first message (pickup line) of sender, recipient reads it when request is accepted
    public String firstMessage;
    // app-time when first message was sent
    public long sentAtAppMinutes;
}
