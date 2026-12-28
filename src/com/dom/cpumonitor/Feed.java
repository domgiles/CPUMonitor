package com.dom.cpumonitor;

/** Where a host's figures come from. The display only ever looks at it; a worker keeps it up to date. */
interface Feed extends Runnable {
    enum State { CONNECTING, CONNECTED, RETRYING, STOPPED }
    /** @param keyChanged the host's identity key isn't the one that was remembered */
    record Status(State state,String message,int nextTry,boolean keyChanged) { }
    Status status();
    Facts facts();
    /** The next sample the display hasn't had, or null. */
    Sample next();
    /** The latest sample if it hasn't been recorded yet, or null. */
    Sample toRecord();
    void startRecording();
    void retry();
}
