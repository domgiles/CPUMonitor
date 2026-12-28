package com.dom.cpumonitor;

import java.util.*;

/** What a host says about itself when it's first reached. Nought or empty for anything it didn't say. */
record Facts(String os,int cores,String cpu,long memoryBytes) {
    static final Facts UNKNOWN=new Facts("",0,"",0);
    String coresText() { return cores==0 ? "" : cores+(cores==1 ? " core" : " cores"); }
    String memoryText() { return memoryBytes==0 ? "" : Math.round(memoryBytes/(double)(1L<<30)*10)/10d>=10 ? Math.round(memoryBytes/(double)(1L<<30))+" GB" : String.format("%.1f GB",memoryBytes/(double)(1L<<30)); }
    String summary() {
        List<String> parts=new ArrayList<>(List.of(os,coresText(),memoryText(),cpu)); parts.removeIf(String::isBlank);
        return String.join(" \u00b7 ",parts);
    }
}
