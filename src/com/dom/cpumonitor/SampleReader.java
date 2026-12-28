package com.dom.cpumonitor;

import java.util.*;
import java.util.regex.*;

/** Turns what collect.sh prints into samples. Counters only mean something as a difference, so the first block is a baseline. */
final class SampleReader {
    private static final double MB=1024*1024;
    private static final Pattern BYTES=Pattern.compile("\"Bytes \\((Read|Write)\\)\"=(\\d+)"),SWAP=Pattern.compile("used = ([0-9.]+)M"),SOLARIS_SWAP=Pattern.compile("([0-9]+)k used");
    /** Cumulative figures at a moment, in seconds and bytes. */
    private record Counters(double seconds,double[] cpu,double read,double write,double swapIn,double swapOut) { }

    private final Map<String,String> facts=new HashMap<>();
    private final Map<String,Double> values=new HashMap<>();
    private final List<String> vmstat=new ArrayList<>();
    private String iostat;
    private double[] cpu;
    private double uptime,read,write;
    private Counters before;

    Facts facts() {
        long memory=(long)fact("memory"); if(memory==0) memory=(long)(fact("memorymb")*MB);
        if(memory==0) memory=(long)(value("MemTotal")*1024);
        String model=facts.getOrDefault("cpu","").replaceAll("\\((R|TM|r|tm)\\)","").replaceAll("\\s+"," ").trim();
        return new Facts(facts.getOrDefault("os",""),(int)fact("cores"),model,memory);
    }
    private double fact(String name) { return number(facts.getOrDefault(name,"")); }
    private static double number(String text) { try { return Double.parseDouble(text.trim()); } catch(NumberFormatException e) { return 0; } }
    private double value(String name) { return values.getOrDefault(name,0d); }

    /**
     * @param millis the clock time to put on a sample
     * @param nanos a steady clock, to measure rates by on hosts that don't send their own
     * @return a sample when this line completes one, or null
     */
    Sample accept(String line,long millis,long nanos) throws CollectionException {
        if(line.startsWith("#fact ")) {
            String[] parts=line.substring(6).split(" ",2); facts.put(parts[0],parts.length>1 ? parts[1].trim() : ""); return null;
        }
        if(line.startsWith("#unsupported")) {
            String os=line.substring(12).trim();
            throw new CollectionException("This host runs "+(os.isEmpty() ? "something" : os)+", which isn\u2019t supported. Linux, macOS and Solaris are.",true);
        }
        if(!line.equals("#end")) { gather(line); return null; }
        String system=facts.getOrDefault("system","");
        Sample sample;
        try {
            sample=switch(system) { case "Linux" -> linux(millis); case "Darwin" -> mac(millis,nanos/1e9); case "SunOS" -> solaris(millis,nanos/1e9); default -> null; };
        } catch(NumberFormatException | IndexOutOfBoundsException e) {
            throw new CollectionException("The host\u2019s figures couldn\u2019t be understood.",true);
        }
        // Total memory outlives the block it came in, for the facts.
        Double total=values.get("MemTotal"); values.clear(); if(total!=null) values.put("MemTotal",total);
        vmstat.clear(); iostat=null; cpu=null; read=write=0;
        return sample;
    }
    private void gather(String line) {
        if(line.startsWith("vmstat ")) { vmstat.add(line.substring(7).trim()); return; }
        if(line.startsWith("iostat ")) { iostat=line.substring(7).trim(); return; }
        if(line.startsWith("cpu ")) { cpu=numbers(line.substring(4)); return; }
        if(line.startsWith("vm.swapusage")) { Matcher m=SWAP.matcher(line); if(m.find()) values.put("swapUsedMb",number(m.group(1))); return; }
        if(line.startsWith("total:") && line.contains("k used")) { Matcher m=SOLARIS_SWAP.matcher(line); if(m.find()) values.put("swapUsedMb",number(m.group(1))/1024); return; }
        if(line.contains("\"Statistics\"")) {
            Matcher m=BYTES.matcher(line); while(m.find()) if(m.group(1).equals("Read")) read+=number(m.group(2)); else write+=number(m.group(2)); return;
        }
        String[] words=line.trim().split("\\s+");
        if(words.length==2 && words[0].matches("[0-9.]+")) { uptime=number(words[0]); return; }
        if(words.length==2 && words[0].matches(".*:n(read|written)")) { if(words[0].endsWith("nread")) read+=number(words[1]); else write+=number(words[1]); return; }
        int colon=line.indexOf(':');
        if(colon>0) values.put(line.substring(0,colon).replace("\"","").trim(),number(line.substring(colon+1).trim().split("[ .]")[0]));
        else if(words.length==2) values.put(words[0],number(words[1]));
    }
    private static double[] numbers(String text) { return Arrays.stream(text.trim().split("\\s+")).mapToDouble(Double::parseDouble).toArray(); }
    private static double rate(double now,double then,double seconds) { return Math.max(0,now-then)/seconds/MB; }

    private Sample linux(long millis) throws CollectionException {
        if(cpu==null || cpu.length<4) throw new CollectionException("The host\u2019s /proc/stat can\u2019t be read.",true);
        double page=Math.max(1,fact("page"));
        Counters now=new Counters(uptime,cpu,value("pgpgin")*1024,value("pgpgout")*1024,value("pswpin")*page,value("pswpout")*page),then=before;
        before=now;
        if(then==null || now.seconds<=then.seconds) return null;
        double[] spent=new double[8]; double total=0;
        for(int i=0;i<Math.min(8,cpu.length);i++) { spent[i]=Math.max(0,now.cpu[i]-then.cpu[i]); total+=spent[i]; } // Guest time is already inside user time.
        if(total==0) return null;
        double seconds=now.seconds-then.seconds,all=value("MemTotal"),
            free=values.containsKey("MemAvailable") ? value("MemAvailable") : value("MemFree")+value("Buffers")+value("Cached");
        return new Sample(millis,(spent[0]+spent[1])*100/total,(spent[2]+spent[5]+spent[6])*100/total,spent[4]*100/total,spent[7]*100/total,
            rate(now.read,then.read,seconds),rate(now.write,then.write,seconds),all==0 ? Double.NaN : (all-free)*100/all,
            rate(now.swapIn,then.swapIn,seconds),rate(now.swapOut,then.swapOut,seconds),(value("SwapTotal")-value("SwapFree"))/1024,
            Math.max(0,value("procs_running")-1),value("procs_blocked")); // One of those running is always the reading itself.
    }
    private Sample mac(long millis,double seconds) throws CollectionException {
        if(iostat==null) throw new CollectionException("The host\u2019s iostat gave no figures.",true);
        double page=Math.max(1,fact("page")),all=fact("memory"); double[] used=numbers(iostat);
        Counters now=new Counters(seconds,used,read,write,value("Swapins")*page,value("Swapouts")*page),then=before;
        before=now;
        if(then==null || seconds<=then.seconds) return null;
        double gone=seconds-then.seconds,memory=(value("Anonymous pages")-value("Pages purgeable")+value("Pages wired down")+value("Pages occupied by compressor"))*page;
        return new Sample(millis,used[0],used[1],Double.NaN,Double.NaN,rate(now.read,then.read,gone),rate(now.write,then.write,gone),
            all==0 ? Double.NaN : Math.min(100,memory*100/all),rate(now.swapIn,then.swapIn,gone),rate(now.swapOut,then.swapOut,gone),
            values.getOrDefault("swapUsedMb",Double.NaN),Math.max(0,value("running")-1),Double.NaN);
    }
    private Sample solaris(long millis,double seconds) throws CollectionException {
        if(vmstat.size()<2) throw new CollectionException("The host\u2019s vmstat gave no figures.",true);
        List<String> names=null; for(String line:vmstat) if(line.contains(" us ")) names=Arrays.asList(line.split("\\s+"));
        if(names==null) throw new CollectionException("The host\u2019s vmstat gave no figures.",true);
        double[] row=numbers(vmstat.get(vmstat.size()-1));
        Counters now=new Counters(seconds,row,read,write,0,0),then=before; before=now;
        if(then==null || seconds<=then.seconds) return null;
        double gone=seconds-then.seconds,all=fact("memorymb")*1024; // "sy" is also the name of the system calls column, so the last one is wanted.
        return new Sample(millis,row[names.lastIndexOf("us")],row[names.lastIndexOf("sy")],Double.NaN,Double.NaN,rate(read,then.read,gone),rate(write,then.write,gone),
            all==0 ? Double.NaN : Math.max(0,Math.min(100,(all-row[names.indexOf("free")])*100/all)),row[names.indexOf("si")]/1024,row[names.indexOf("so")]/1024,
            values.getOrDefault("swapUsedMb",Double.NaN),row[names.indexOf("r")],row[names.indexOf("b")]);
    }
}
