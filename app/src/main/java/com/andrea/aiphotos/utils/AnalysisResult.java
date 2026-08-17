package com.andrea.aiphotos.utils;

import androidx.annotation.NonNull;

public class AnalysisResult {

    private final float realPercent;
    private final float aiPercent;
    private final String method;

    public AnalysisResult(float realPercent, float aiPercent, String method) {
        this.realPercent     = realPercent;
        this.aiPercent       = aiPercent;
        this.method          = method;
    }

    public float getRealPercent()      { return realPercent; }
    public float getAiPercent()        { return aiPercent; }
    public String getMethod()          { return method; }

    @NonNull
    @Override
    public String toString() {
        return String.format("[%s] Real: %.1f%%  AI: %.1f%%",
                method, realPercent, aiPercent);
    }
}