package com.fogoltor.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Список варіантів: ЛКМ - наступний, ПКМ - попередній. */
public class ModeSetting extends Setting<String> {
    private final List<String> modes;
    private int index;

    public ModeSetting(String name, String selected, String... modes) {
        super(name, selected);
        this.modes = Collections.unmodifiableList(Arrays.asList(modes));
        this.index = Math.max(0, this.modes.indexOf(selected));
        this.value = this.modes.get(index);
    }

    public List<String> getModes() {
        return modes;
    }

    public int getIndex() {
        return index;
    }

    public boolean is(String mode) {
        return value.equalsIgnoreCase(mode);
    }

    public void next() {
        index = (index + 1) % modes.size();
        value = modes.get(index);
    }

    public void previous() {
        index = (index - 1 + modes.size()) % modes.size();
        value = modes.get(index);
    }

    @Override
    public void setValue(String newValue) {
        int i = modes.indexOf(newValue);
        if (i >= 0) {
            index = i;
            value = newValue;
        }
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement element) {
        setValue(element.getAsString());
    }
}
