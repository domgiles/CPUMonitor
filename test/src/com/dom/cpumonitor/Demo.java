package com.dom.cpumonitor;

import java.time.*;
import java.util.*;

/** Made-up hosts with believable figures, the same every time, for the tests and the guide's screenshots. */
final class Demo {
    private Demo() { }
    static final List<Host> HOSTS=List.of(
        new Host("RAC node 1","rac1.example.com",22,"oracle","env(PW)",null,"Production cluster"),
        new Host("RAC node 2","rac2.example.com",22,"oracle","env(PW)",null,"Production cluster"),
        new Host("Application server","app1.example.com",2222,"opc","","/home/me/.ssh/id_ed25519",null),
        new Host("Build Mac","mac1.example.com",22,"build","env(PW)",null,null),
        new Host("Reporting","rpt1.example.com",22,"oracle","env(PW)",null,null),
        new Host("Test database","test1.example.com",22,"oracle","env(PW)",null,null));
    private static final long END=LocalDateTime.of(2026,12,28,10,30,18).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();

    static final class Feeds implements HostMonitor.Factory {
        @Override public HostMonitor create(Host host) { return new HostMonitor(host,new Made(host)); }
    }
    private static final class Made implements Feed {
        private final Deque<Sample> samples=new ArrayDeque<>();
        private final int kind;
        Made(Host host) {
            kind=HOSTS.indexOf(host); if(kind<0 || kind>=4) return;
            Random random=new Random(40+kind); double memory=new double[]{61,58,37,72}[kind],drift=0;
            for(int i=0;i<120;i++) {
                drift=drift*.85+random.nextGaussian()*2.2; double burst=i%30>=22-kind && i%30<27 ? 1 : 0;
                double user=Math.max(1,new double[]{38,31,14,22}[kind]+drift+burst*new double[]{17,22,30,41}[kind]),system=user*.22+random.nextDouble()*1.5;
                double wait=kind==3 ? Double.NaN : new double[]{7,5,.6}[kind]*(1+burst)+random.nextDouble()*1.4;
                double read=new double[]{310,265,12,40}[kind]*(.85+random.nextDouble()*.3+burst*.7),write=new double[]{120,105,30,66}[kind]*(.8+random.nextDouble()*.4+burst*.5);
                boolean swapping=kind==1 && i>=70 && i<84;
                samples.add(new Sample(END-(119-i)*2000L,user,system,wait,kind==3 ? Double.NaN : 0,read,write,memory+Math.sin(i/24d)*1.5+i*.01,0,swapping ? 3+random.nextDouble()*5 : 0,
                    kind==1 ? 412 : 0,Math.round(user/100*new int[]{32,32,8,20}[kind]*1.1+random.nextDouble()*2+burst*3),kind==3 ? Double.NaN : Math.round(random.nextDouble()*2+(kind<2 ? 1 : -1.2)+.2)));
            }
        }
        @Override public Status status() {
            if(kind==5) return new Status(State.STOPPED,"The host refused the login. Check the username and the password or SSH key.",1,false);
            return kind==4 ? new Status(State.RETRYING,"The host didn\u2019t answer in time. Check the network and any firewall.",2,false) : new Status(State.CONNECTED,"",1,false);
        }
        @Override public Facts facts() {
            return switch(kind) {
                case 0,1 -> new Facts("Oracle Linux Server 9.4",32,"Intel Xeon Platinum 8358 CPU @ 2.60GHz",256L<<30);
                case 2 -> new Facts("Ubuntu 24.04.1 LTS",8,"AMD EPYC 7J13 64-Core Processor",64L<<30); case 3 -> new Facts("macOS 26.2",20,"Apple M1 Ultra",64L<<30); default -> Facts.UNKNOWN;
            };
        }
        @Override public Sample next() { return samples.poll(); }
        @Override public Sample toRecord() { return null; }
        @Override public void startRecording() { }
        @Override public void retry() { }
        @Override public void run() { }
    }
}
