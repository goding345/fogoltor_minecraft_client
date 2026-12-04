package com.fogoltor.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class NumberSetting extends Setting<Double> {
    private final double min;
    private final double max;
    private final double step;

    public NumberSetting(String name, double value, double min, double max, double step) {
        super(name, value);
        this.min = min;
        this.max = max;
        this.step = step;
        setValue(value);
    }

    @Override
    public void setValue(Double newValue) {
        double v = Math.max(min, Math.min(max, newValue));
        if (step > 0) {
            v = min + Math.round((v - min) / step) * step;
            v = Math.round(v * 1.0E6) / 1.0E6;
        }
        value = Math.max(min, Math.min(max, v));
    }

    public int getInt() {
        return (int) Math.round(value);
    }

    public float getFloat() {
        return value.floatValue();
    }

    public double getMin() {
        return min;
    }

    public double getMax() {
        return max;
    }

    public double getStep() {
        return step;
    }

    /** Положення значення на шкалі від 0 до 1. */
    public double getRatio() {
        return max == min ? 0 : (value - min) / (max - min);
    }

    public void setRatio(double ratio) {
        double r = Math.max(0, Math.min(1, ratio));
        setValue(min + r * (max - min));
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(value);
    }

    @Override
    public void fromJson(JsonElement element) {
        setValue(element.getAsDouble());
    }
}
