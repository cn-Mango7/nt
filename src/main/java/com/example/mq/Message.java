package com.example.mq;
public class Message {
    private int type;
    private String topic;
    private byte[] body;
    public Message() {}
    public Message(int type, String topic, byte[] body) {
        this.type = type; this.topic = topic; this.body = body;
    }
    public int getType() { return type; }
    public String getTopic() { return topic; }
    public byte[] getBody() { return body; }
}
