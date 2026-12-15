package com.imba.client.setting;

public class SettingGroup {
    private final boolean enabled;
    private final int id;

    public SettingGroup(boolean enabled, int id) {
        this.enabled = enabled;
        this.id = id;
    }

    public boolean isEnabled() { return enabled; }
    public int getId() { return id; }
}
