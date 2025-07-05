package in.nishantapps.zentithllmai.models;

public class Message {
    private String text;
    private boolean isUser;
    private long responseTime;
    private double firstTokenTime;
    private double prefillSpeed;
    private double decodeSpeed;
    private double latency;
    private String thinkingText;
    private boolean showStats;
    private boolean isDone;

    public Message() {}

    public Message(String text, boolean isUser) {
        this.text = text;
        this.isUser = isUser;
        this.responseTime = 0;
        this.firstTokenTime = 0;
        this.prefillSpeed = 0;
        this.decodeSpeed = 0;
        this.latency = 0;
        this.thinkingText = "";
        this.showStats = false; // Default to hidden
        this.isDone = false;
    }

    public String getText() { return text; }
    public boolean isUser() { return isUser; }
    public long getResponseTime() { return responseTime; }
    public double getFirstTokenTime() { return firstTokenTime; }
    public double getPrefillSpeed() { return prefillSpeed; }
    public double getDecodeSpeed() { return decodeSpeed; }
    public double getLatency() { return latency; }
    public String getThinkingText() { return thinkingText; }
    public boolean isShowStats() { return showStats; }
    public boolean isDone() { return isDone; }

    public void setText(String text) {
        this.text = text;
    }

    public void setResponseTime(long responseTime) {
        this.responseTime = responseTime;
    }

    public void setFirstTokenTime(double firstTokenTime) {
        this.firstTokenTime = firstTokenTime;
    }

    public void setPrefillSpeed(double prefillSpeed) {
        this.prefillSpeed = prefillSpeed;
    }

    public void setDecodeSpeed(double decodeSpeed) {
        this.decodeSpeed = decodeSpeed;
    }

    public void setLatency(double latency) {
        this.latency = latency;
    }

    public void setThinkingText(String thinkingText) {
        this.thinkingText = thinkingText;
    }

    public void setShowStats(boolean showStats) {
        this.showStats = showStats;
    }

    public void setDone(boolean done) {
        isDone = done;
    }
}

