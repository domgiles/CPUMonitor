package com.dom.cpumonitor;

import java.util.*;

/**
 * One host on the display, with its own worker so that it can come and go while the others carry on.
 * History and state belong to the Swing event thread; the worker only publishes samples.
 */
final class HostMonitor {
    interface Factory { HostMonitor create(Host host); }
    /** A sample, and whether the host was away just before it. */
    record Point(Sample sample,boolean afterGap) { long time() { return sample.time(); } }
    private static final int SAMPLES=120;

    final Host host;
    final Feed feed;
    private final WorkerGroup workers=new WorkerGroup();
    private final Deque<Point> points=new ArrayDeque<>();
    private Feed.Status status;
    private Facts facts;
    private boolean gap;

    HostMonitor(Host host,Feed feed) {
        this.host=host; this.feed=feed; status=feed.status(); facts=feed.facts();
        workers.add("cpumonitor-poll "+host.name(),feed);
    }
    String name() { return host.name(); }
    Feed.State state() { return status.state(); }
    boolean connected() { return state()==Feed.State.CONNECTED; }
    String message() { return status.message(); }
    boolean keyChanged() { return status.keyChanged(); }
    int nextTry() { return status.nextTry(); }
    Facts facts() { return facts; }
    Collection<Point> points() { return Collections.unmodifiableCollection(points); }
    /** The latest reading, or null while there isn't one. */
    Sample sample() { return connected() && !points.isEmpty() ? points.getLast().sample() : null; }

    boolean canRetry() { return state()==Feed.State.STOPPED; }
    void retry() { feed.retry(); status=feed.status(); }
    void start() { workers.start(); }
    void requestStop() { workers.requestStop(); }
    /** Waits for the worker, so never call it on the Swing event thread. */
    void close() { workers.close(); }

    /** Takes in anything new from the worker. True when there is something to redraw. */
    boolean refresh(int refreshSeconds) {
        Feed.Status before=status; Facts known=facts; boolean changed=false;
        for(Sample sample;(sample=feed.next())!=null;changed=true) {
            points.addLast(new Point(sample,gap && !points.isEmpty())); gap=false;
            while(points.size()>SAMPLES || points.getFirst().time()<sample.time()-SAMPLES*1000L*refreshSeconds) points.removeFirst();
        }
        // After the samples, so that one is never shown against the state from before it.
        status=feed.status(); facts=feed.facts(); changed|=!status.equals(before) || !facts.equals(known);
        if(!connected()) gap=true;
        return changed;
    }
}
