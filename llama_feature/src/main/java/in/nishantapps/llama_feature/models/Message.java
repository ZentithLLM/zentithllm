package in.nishantapps.llama_feature.models;

public class Message {
    private String text;
    private boolean isUser;
    private long responseTime;
    private double firstTokenTime;
    private double prefillSpeed;
    private double decodeSpeed;
    private double latency;
    private boolean done;

    public Message(String text, boolean isUser) {
        this.text = text;
        this.isUser = isUser;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean isUser() {
        return isUser;
    }

    public void setUser(boolean user) {
        isUser = user;
    }

    public long getResponseTime() {
        return responseTime;
    }

    public void setResponseTime(long responseTime) {
        this.responseTime = responseTime;
    }

    public double getFirstTokenTime() {
        return firstTokenTime;
    }

    public void setFirstTokenTime(double firstTokenTime) {
        this.firstTokenTime = firstTokenTime;
    }

    public double getPrefillSpeed() {
        return prefillSpeed;
    }

    public void setPrefillSpeed(double prefillSpeed) {
        this.prefillSpeed = prefillSpeed;
    }

    public double getDecodeSpeed() {
        return decodeSpeed;
    }

    public void setDecodeSpeed(double decodeSpeed) {
        this.decodeSpeed = decodeSpeed;
    }

    public double getLatency() {
        return latency;
    }

    public void setLatency(double latency) {
        this.latency = latency;
    }

    public boolean isDone() {
        return done;
    }

    public void setDone(boolean done) {
        this.done = done;
    }
}
