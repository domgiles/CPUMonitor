package com.dom.cpumonitor;

import java.util.concurrent.*;
import java.util.function.IntSupplier;
import java.util.logging.*;

/** Keeps one host's figures coming: connects, reads, and after a failure tries again or waits to be asked. */
final class HostPoller implements Feed {
    /** Reads samples until interrupted, or fails. */
    interface Collector { void collect(Host host,IntSupplier seconds,Progress progress) throws Exception; }
    interface Progress { void facts(Facts facts); void sample(Sample sample); }
    private static final Logger logger=Logger.getLogger(HostPoller.class.getName());
    private static final int WAITING=300;

    private final Host host;
    private final IntSupplier seconds;
    private final Collector collector;
    private final long delay;
    private final BlockingQueue<Boolean> asked=new ArrayBlockingQueue<>(1);
    private final BlockingDeque<Sample> fresh=new LinkedBlockingDeque<>(WAITING);
    private volatile Status status=new Status(State.CONNECTING,"",1,false);
    private volatile Facts facts=Facts.UNKNOWN;
    private volatile Sample latest,recorded;

    HostPoller(Host host,IntSupplier seconds) { this(host,seconds,HostPoller::overSsh,RetryPolicy.DELAY_MILLIS); }
    HostPoller(Host host,IntSupplier seconds,Collector collector,long delay) { this.host=host; this.seconds=seconds; this.collector=collector; this.delay=delay; }

    @Override public Status status() { return status; }
    @Override public Facts facts() { return facts; }
    @Override public Sample next() { return fresh.poll(); }
    @Override public void startRecording() { recorded=latest; }
    @Override public Sample toRecord() { Sample sample=latest; if(sample==recorded) return null; recorded=sample; return sample; }
    @Override public void retry() { if(status.state()==State.STOPPED && asked.offer(true)) status=new Status(State.CONNECTING,"",1,false); }

    @Override public void run() {
        RetryPolicy.Tries tries=new RetryPolicy.Tries();
        Progress progress=new Progress() {
            @Override public void facts(Facts found) { facts=found; }
            @Override public void sample(Sample sample) {
                // Connected first: whoever takes a sample off the queue must already be able to see that.
                tries.worked(); status=new Status(State.CONNECTED,"",1,false);
                latest=sample; while(!fresh.offer(sample)) fresh.poll();
            }
        };
        try {
            while(!Thread.currentThread().isInterrupted()) {
                try { collector.collect(host,seconds,progress); }
                catch(InterruptedException | java.io.InterruptedIOException e) { return; }
                catch(Exception e) {
                    if(Thread.currentThread().isInterrupted()) return;
                    ErrorReporter.report(logger,Level.WARNING,host.name(),e);
                    boolean again=tries.again(e);
                    status=new Status(again ? State.RETRYING : State.STOPPED,ErrorReporter.describe(e),tries.next(),e instanceof com.jcraft.jsch.JSchChangedHostKeyException);
                    if(again) Thread.sleep(delay);
                    else { asked.take(); tries.reset(); }
                }
            }
        } catch(InterruptedException e) { Thread.currentThread().interrupt(); }
    }

    private static void overSsh(Host host,IntSupplier seconds,Progress progress) throws Exception {
        try(SshHost ssh=SshHost.connect(host)) {
            while(true) { // Once for each refresh interval; the login is kept when that changes.
                int every=seconds.getAsInt(); SampleReader reader=new SampleReader();
                ssh.collect(every,()->seconds.getAsInt()==every,line->{
                    Sample sample=reader.accept(line,System.currentTimeMillis(),System.nanoTime());
                    if(line.equals("#end")) progress.facts(reader.facts());
                    if(sample!=null) progress.sample(sample);
                    return true;
                });
            }
        }
    }
    /** Logs in and reads one block of figures, to prove that a host can be monitored. */
    static Facts test(Host host) throws Exception {
        try(SshHost ssh=SshHost.connect(host)) {
            SampleReader reader=new SampleReader();
            ssh.collect(1,()->true,line->{ reader.accept(line,System.currentTimeMillis(),System.nanoTime()); return !line.equals("#end"); });
            return reader.facts();
        }
    }
}
