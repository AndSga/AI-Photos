package com.andrea.aiphotos.utils;
public class AnalysisResult {

    private final float realPercent;
    private final float aiPercent;
    private final String method;

    private final double highFreqRatio;
    private final double spectralFlatness;
    private final double peakToAvgRatio;

    public AnalysisResult(float realPercent, float aiPercent, String method,
                          double highFreqRatio, double spectralFlatness, double peakToAvgRatio) {
        this.realPercent     = realPercent;
        this.aiPercent       = aiPercent;
        this.method          = method;
        this.highFreqRatio   = highFreqRatio;
        this.spectralFlatness= spectralFlatness;
        this.peakToAvgRatio  = peakToAvgRatio;
    }

    public float getRealPercent()      { return realPercent; }
    public float getAiPercent()        { return aiPercent; }
    public String getMethod()          { return method; }
    public double getHighFreqRatio()   { return highFreqRatio; }
    public double getSpectralFlatness(){ return spectralFlatness; }
    public double getPeakToAvgRatio()  { return peakToAvgRatio; }

    @Override
    public String toString() {
        return String.format("[%s] Real: %.1f%%  AI: %.1f%%  (HFR=%.3f, SF=%.3f, PAR=%.3f)",
                method, realPercent, aiPercent, highFreqRatio, spectralFlatness, peakToAvgRatio);
    }
}