package com.fogoltor.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import org.lwjgl.input.Keyboard;

public class KeySetting extends Setting<Integer> {
    public KeySetting(String name, int key) {
        super(name, key);
    }

    public int getKey() {
        return value;
    }

    public String getKeyName() {
        if (value <= 0) {
            return "None";
        }
        String name = Keyboard.getKeyName(value);
        return name == null ? "Key " + value : name;
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement element) {
        value = element.getAsInt();
    }
}
