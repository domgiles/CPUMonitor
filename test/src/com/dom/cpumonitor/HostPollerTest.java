package com.dom.cpumonitor;

import static org.junit.jupiter.api.Assertions.*;
import com.jcraft.jsch.JSchException;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;

class HostPollerTest {
    private static final Host HOST=new Host("a","a",22,"u","p",null,null);
    static Sample sample(long time,double user) { return new Sample(time,user,1,0,0,1,1,50,0,0,0,1,0); }
    private static void until(BooleanSupplier done) throws Exception { long end=System.nanoTime()+5_000_000_000L; while(!done.getAsBoolean()) { if(System.nanoTime()>end) fail("Timed out"); Thread.sleep(5); } }
    private static WorkerGroup start(HostPoller poller) { WorkerGroup workers=new WorkerGroup(); workers.add("test",poller); workers.start(); return workers; }

    @Test void givesUpAfterThreeTriesAndStartsAgainWhenAsked() throws Exception {
        AtomicInteger calls=new AtomicInteger();
        HostPoller poller=new HostPoller(HOST,()->1,(host,seconds,progress)->{ calls.incrementAndGet(); throw new CollectionException("Gone",false); },1);
        try(WorkerGroup workers=start(poller)) {
            until(()->poller.status().state()==Feed.State.STOPPED); assertEquals(3,calls.get()); assertEquals("Gone",poller.status().message());
            poller.retry(); until(()->calls.get()==6);
        }
    }
    @Test void aRefusedLoginIsTriedOnce() throws Exception {
        AtomicInteger calls=new AtomicInteger();
        HostPoller poller=new HostPoller(HOST,()->1,(host,seconds,progress)->{ calls.incrementAndGet(); throw new JSchException("Auth fail for methods 'password'"); },1);
        try(WorkerGroup workers=start(poller)) { until(()->poller.status().state()==Feed.State.STOPPED); Thread.sleep(30); assertEquals(1,calls.get()); }
    }
    @Test void aDroppedConnectionComesBackWithAGapInTheChart() throws Exception {
        AtomicInteger calls=new AtomicInteger(); AtomicBoolean go=new AtomicBoolean();
        HostPoller poller=new HostPoller(HOST,()->1,(host,seconds,progress)->{
            int call=calls.incrementAndGet(); if(call==2) while(!go.get()) Thread.sleep(2);
            progress.sample(sample(call*1000L,call)); if(call==1) throw new CollectionException("Dropped",false); Thread.sleep(60_000);
        },1);
        HostMonitor monitor=new HostMonitor(HOST,poller); monitor.start();
        until(()->calls.get()==2); monitor.refresh(1); assertEquals(Feed.State.RETRYING,monitor.state()); assertNull(monitor.sample());
        go.set(true); until(()->{ monitor.refresh(1); return monitor.points().size()==2; });
        assertEquals(java.util.List.of(false,true),monitor.points().stream().map(HostMonitor.Point::afterGap).toList()); assertEquals(3,monitor.sample().busy());
        monitor.close();
    }
    @Test void eachSampleIsRecordedOnceAndNoneFromBefore() throws Exception {
        AtomicReference<HostPoller.Progress> out=new AtomicReference<>();
        HostPoller poller=new HostPoller(HOST,()->1,(host,seconds,progress)->{ out.set(progress); Thread.sleep(60_000); },1);
        try(WorkerGroup workers=start(poller)) {
            until(()->out.get()!=null); out.get().sample(sample(1,1)); poller.startRecording(); assertNull(poller.toRecord());
            out.get().sample(sample(2,2)); assertEquals(2,poller.toRecord().time()); assertNull(poller.toRecord());
        }
    }
}
