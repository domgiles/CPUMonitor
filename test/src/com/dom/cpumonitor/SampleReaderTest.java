package com.dom.cpumonitor;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SampleReaderTest {
    private static Sample read(SampleReader reader,long second,String text) throws Exception {
        Sample sample=null;
        for(String line:text.split("\n")) { Sample found=reader.accept(line,second*1000,second*1_000_000_000L); if(found!=null) sample=found; }
        return sample;
    }
    private static String linux(double uptime,String cpu,long in,long out,long swapped,int running,int blocked) {
        return uptime+" 99.0\ncpu  "+cpu+"\nprocs_running "+running+"\nprocs_blocked "+blocked+"\nMemTotal:       8000000 kB\nMemFree:  100 kB\nMemAvailable:   6000000 kB\nSwapTotal: 2048 kB\nSwapFree: 1024 kB\n"
            +"pgpgin "+in+"\npgpgout "+out+"\npswpin 0\npswpout "+swapped+"\n#end";
    }
    @Test void linuxCountersBecomeRates() throws Exception {
        SampleReader reader=new SampleReader();
        assertNull(read(reader,1,"#fact system Linux\n#fact os Oracle Linux Server 9.4\n#fact cores 4\n#fact cpu Intel(R) Xeon(R) Gold\n#fact page 4096\n"+linux(100,"100 0 100 1000 0 0 0 0 0 0",0,0,0,1,0)),"The first block is only a baseline");
        Sample s=read(reader,3,linux(102,"130 10 110 1130 10 5 5 0 40 0",4096,2048,512,4,2)); // 200 ticks went by; guest time is already in user time
        assertEquals(20,s.user(),1e-9); assertEquals(10,s.system(),1e-9); assertEquals(5,s.ioWait(),1e-9); assertEquals(0,s.stolen(),1e-9); assertEquals(30,s.busy(),1e-9);
        assertEquals(2,s.read(),1e-9); assertEquals(1,s.write(),1e-9); assertEquals(1,s.swapOut(),1e-9); assertEquals(25,s.memory(),1e-9);
        assertEquals(1,s.swapUsedMb(),1e-9); assertEquals(3,s.runQueue(),"Leaves out the reading itself"); assertEquals(2,s.blocked());
        assertEquals("Oracle Linux Server 9.4 \u00b7 4 cores \u00b7 7.6 GB \u00b7 Intel Xeon Gold",reader.facts().summary());
    }
    @Test void aRestartedCounterNeverGoesNegative() throws Exception {
        SampleReader reader=new SampleReader(); read(reader,1,"#fact system Linux\n"+linux(100,"100 0 100 1000 0 0 0 0",9999,9999,0,1,0));
        Sample s=read(reader,2,linux(101,"110 0 100 1010 0 0 0 0",5,5,0,1,0));
        assertEquals(0,s.read()); assertEquals(0,s.write()); assertNull(read(reader,3,linux(10,"1 0 1 10 0 0 0 0",0,0,0,1,0)),"After a reboot it starts again");
    }
    private static String mac(long read,long write) {
        return "iostat  13  9 78  7.49 6.43 5.14\nPages free:   25914.\nPages wired down:   300.\nPages purgeable:   100.\n\"Translation faults\":   652387455.\nAnonymous pages:   600.\nPages occupied by compressor:   200.\nSwapins:  0.\nSwapouts:  0.\n"
            +"vm.swapusage: total = 2048.00M  used = 512.50M  free = 1535.50M  (encrypted)\n  |   \"Statistics\" = {\"Bytes (Read)\"="+read+",\"Errors (Write)\"=0,\"Bytes (Write)\"="+write+"}\n  |   \"Statistics\" = {\"Bytes (Read)\"=0,\"Bytes (Write)\"=0}\nrunning 3\n#end";
    }
    @Test void macFigures() throws Exception {
        SampleReader reader=new SampleReader(); String facts="#fact system Darwin\n#fact memory "+2000L*16384+"\n#fact page 16384\n";
        assertNull(read(reader,1,facts+mac(0,0))); Sample s=read(reader,3,mac(4L<<20,2L<<20));
        assertEquals(13,s.user()); assertEquals(9,s.system()); assertTrue(Double.isNaN(s.ioWait())); assertEquals(22,s.busy());
        assertEquals(2,s.read(),1e-9); assertEquals(1,s.write(),1e-9); assertEquals(50,s.memory(),1e-9); assertEquals(512.5,s.swapUsedMb()); assertEquals(2,s.runQueue());
    }
    private static String solaris(long bytes) {
        return "vmstat  kthr      memory            page            disk          faults      cpu\nvmstat  r b w   swap  free  si  so pi po fr de sr s0 s1 -- --   in   sy   cs us sy id\n"
            +"vmstat  9 9 9 1 1 9 9 0 0 0 0 0 1 1 0 0 400 900 300 99 1 0\nvmstat  3 1 0 9000000 524288 1024 2048 0 0 0 0 0 1 1 0 0 400 900 300 21 7 72\nsd:0:sd0:nread\t"+bytes+"\nsd:0:sd0:nwritten\t0\n"
            +"total: 100k bytes allocated + 20k reserved = 2048k used, 900k available\n#end";
    }
    @Test void solarisFiguresUseTheLastLineAndTheRightSyColumn() throws Exception {
        SampleReader reader=new SampleReader();
        assertNull(read(reader,1,"#fact system SunOS\n#fact memorymb 1024\n"+solaris(0))); Sample s=read(reader,3,solaris(6L<<20));
        assertEquals(21,s.user()); assertEquals(7,s.system()); assertEquals(3,s.runQueue()); assertEquals(1,s.blocked()); assertEquals(50,s.memory(),1e-9);
        assertEquals(1,s.swapIn()); assertEquals(2,s.swapOut()); assertEquals(3,s.read(),1e-9); assertEquals(2,s.swapUsedMb());
    }
    @Test void anUnknownSystemIsNamedAndNotRetried() {
        CollectionException e=assertThrows(CollectionException.class,()->new SampleReader().accept("#unsupported AIX",0,0));
        assertTrue(e.getMessage().contains("AIX")); assertFalse(RetryPolicy.isRetryable(e));
    }
    @Test void garbledFiguresAreReported() throws Exception {
        SampleReader reader=new SampleReader(); reader.accept("#fact system Darwin",0,0); reader.accept("iostat ",0,0);
        assertThrows(CollectionException.class,()->reader.accept("#end",0,0));
    }
    @Test void theScriptTakesTheInterval() throws Exception { assertTrue(SshHost.script(7).contains("\nn=7\n")); }
}
