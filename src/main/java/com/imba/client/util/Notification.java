package com.imba.client.util;

public class Notification {
    public enum Type { SUCCESS, INFO, WARNING, ERROR }

    private final String title;
    private final String message;
    private final int ticks;
    private final Type type;

    public Notification(String title, String message, int ticks, Type type) {
        this.title = title;
        this.message = message;
        this.ticks = ticks;
        this.type = type;
    }

    public String getTitle() { return title; }
    public String getMessage() { return message; }
    public int getTicks() { return ticks; }
    public Type getType() { return type; }
}
