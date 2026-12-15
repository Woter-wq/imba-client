package com.imba.client.setting;

public class Setting<T> {
    private final String name;
    private T value;
    private final T min;
    private final T max;

    // Для слайдеров (с min/max)
    public Setting(String name, T value, T min, T max) {
        this.name = name;
        this.value = value;
        this.min = min;
        this.max = max;
    }

    // Для булевых настроек (без min/max) — двухаргументный конструктор
    public Setting(String name, T value) {
        this.name = name;
        this.value = value;
        this.min = null;
        this.max = null;
    }

    public String getName() { return name; }
    public T getValue() { return value; }
    public void setValue(T v) { value = v; }

    @SuppressWarnings("unchecked")
    public T getMin() { return min; }
    @SuppressWarnings("unchecked")
    public T getMax() { return max; }
}
