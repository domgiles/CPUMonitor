package com.dom.cpumonitor;

/** Choices that last until the application closes. The workers read them as they go. */
final class Preference {
    private volatile int refreshSeconds=2;
    private volatile boolean rescaling=true;
    int refreshSeconds() { return refreshSeconds; }
    void setRefreshSeconds(int seconds) {
        if(seconds<1 || seconds>10) throw new IllegalArgumentException("Refresh rate must be between 1 and 10 seconds");
        refreshSeconds=seconds;
    }
    boolean isRescaling() { return rescaling; }
    void setRescaling(boolean rescaling) { this.rescaling=rescaling; }
}
