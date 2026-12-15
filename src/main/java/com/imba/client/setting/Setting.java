package com.imba.client.setting;

public class Setting<T> {
    private final String name;
    private T value;
    private final T min, max;

    public Setting(String name, T value, T min, T max) {
        this.name = name;
        this.value = value;
        this.min = min;
        this.max = max;
    }

    public String getName() { return name; }
    public T getValue() { return value; }
    public void setValue(T v) { value = v; }

    @SuppressWarnings("unchecked")
    public T getMin() { return min; }
    @SuppressWarnings("unchecked")
    public T getMax() { return max; }
}
