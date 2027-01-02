package com.dom.cpumonitor;

import static org.junit.jupiter.api.Assertions.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;

class SmallPartsTest {
    @Test void passwordsRoundTripAndOldOnesStillRead() throws Exception {
        String hidden=Passwords.scramble("p\u00e4ss(1)"); assertTrue(Passwords.isScrambled(hidden)); assertEquals("p\u00e4ss(1)",Passwords.reveal(hidden)); assertEquals(hidden,Passwords.scramble(hidden));
        assertEquals("env(X)",Passwords.scramble("env(X)")); assertEquals("",Passwords.scramble("")); assertThrows(IllegalArgumentException.class,()->Passwords.reveal("env(NOT_SET_ANYWHERE)"));
        assertEquals("example",Passwords.reveal("enc(xrPd0zdSQqw=)")); assertThrows(java.security.GeneralSecurityException.class,()->Passwords.reveal("enc2(AAAA)"));
    }
    @Test void aRecordingLeavesMissingFiguresEmpty() {
        StringWriter out=new StringWriter(); PrintWriter writer=new PrintWriter(out); RecordingCsv.writeHeader(writer);
        RecordingCsv.writeSample(writer,"Node, 1",new Sample(0,1,2,Double.NaN,Double.NaN,3,4,50,0,0,0,2,Double.NaN)); writer.flush();
        String[] lines=out.toString().split("\r\n"); assertTrue(lines[1].matches("\"Node, 1\",\\d\\d:\\d\\d:\\d\\d,1\\.00,2\\.00,,,3\\.00,4\\.00,50\\.00,0\\.00,0\\.00,0\\.00,2\\.00,"),lines[1]);
        assertEquals(lines[0].split(",",-1).length,lines[1].replace("Node, 1","").split(",",-1).length);
    }
    @Test void theIconIsThereAtEverySize() throws Exception {
        BufferedImage icon=AppIcon.image(); assertEquals(512,icon.getWidth()); assertEquals(0,icon.getRGB(0,0)>>>24);
        BufferedImage mac=AppIcon.withSpaceAround(icon); assertEquals(636,mac.getWidth()); assertEquals(0,mac.getRGB(318,50)>>>24); assertEquals(255,mac.getRGB(318,100)>>>24);
        assertEquals(java.util.List.of(16,20,24,32,40,48,64,128,256),AppIcon.images().stream().map(i->i.getWidth(null)).toList());
    }
    @Test void commandLine() throws Exception {
        assertEquals(new CPUMonitorMain.Choices(Path.of("cpu.xml"),false,null),CPUMonitorMain.choices(new String[0]));
        assertEquals(CPUMonitorFrame.Corner.BOTTOM_RIGHT,CPUMonitorMain.choices(new String[]{"-md"}).corner()); assertEquals(CPUMonitorFrame.Corner.TOP_LEFT,CPUMonitorMain.choices(new String[]{"--small","top-left"}).corner());
        assertTrue(CPUMonitorMain.choices(new String[]{"-c","x.xml","-dd"}).chosen()); assertThrows(ConfigurationException.class,()->CPUMonitorMain.choices(new String[]{"--small","middle"}));
    }
    @Test void everyViewDrawsWithAndWithoutFigures() throws Exception {
        Demo.Feeds feeds=new Demo.Feeds();
        for(Theme.Appearance look:new Theme.Appearance[]{Theme.Appearance.WHITE,Theme.Appearance.BLACK}) {
            javax.swing.SwingUtilities.invokeAndWait(()->Theme.apply(look,false));
            for(Host host:Demo.HOSTS) javax.swing.SwingUtilities.invokeAndWait(()->{
                HostMonitor monitor=feeds.create(host); Runnable none=()->{};
                java.util.List<Component> views=java.util.List.of(new HostStrip(monitor,()->true,false,none,none),new HostStrip(monitor,()->true,true,none,none),new HostPage(monitor,()->false,none,none,none));
                monitor.refresh(2); ((HostStrip)views.get(0)).update(); ((HostStrip)views.get(1)).update(); ((HostPage)views.get(2)).update();
                for(Component view:views) { view.setSize(900,700); layOut(view); BufferedImage image=new BufferedImage(900,700,BufferedImage.TYPE_INT_RGB); Graphics g=image.createGraphics(); view.paint(g); g.dispose(); }
            });
        }
    }
    @Test void aHostThatWontConnectCanBeEditedWhereItsProblemIsShown() throws Exception {
        javax.swing.SwingUtilities.invokeAndWait(()->{
            for(boolean slim:new boolean[]{false,true}) for(Host host:Demo.HOSTS) {
                HostMonitor monitor=new Demo.Feeds().create(host); monitor.refresh(2); int[] edits={0};
                HostStrip strip=new HostStrip(monitor,()->true,slim,()->edits[0]++,()->fail("That was the wrong button"));
                javax.swing.JButton edit=button(strip,"Edit\u2026"); assertEquals(Demo.HOSTS.indexOf(host)>=4,edit!=null,host.name());
                if(edit!=null) { edit.doClick(); assertEquals(1,edits[0]); }
            }
        });
    }
    /** The button with this label, unless it or something around it is hidden. */
    private static javax.swing.JButton button(Container view,String label) {
        for(Component child:view.getComponents()) {
            if(!child.isVisible()) continue;
            if(child instanceof javax.swing.JButton button && label.equals(button.getText())) return button;
            if(child instanceof Container inner) { javax.swing.JButton found=button(inner,label); if(found!=null) return found; }
        }
        return null;
    }
    static void layOut(Component view) { view.doLayout(); if(view instanceof Container inner) for(Component child:inner.getComponents()) layOut(child); }
    @Test void macHostsShowNoIoWaitInTheKey() {
        HostMonitor mac=new Demo.Feeds().create(Demo.HOSTS.get(3)); mac.refresh(2);
        assertEquals(Set.of("User","System"),HistoryChart.Kind.CPU.shown(java.util.List.of(mac)));
    }
}
