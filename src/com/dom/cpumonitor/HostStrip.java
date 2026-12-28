package com.dom.cpumonitor;

import java.awt.*;
import java.util.function.BooleanSupplier;
import javax.swing.*;

/** One host's CPU chart with its disk chart beside it: a card in the main window, a slim band in the small one. */
final class HostStrip extends JPanel {
    /** The narrowest a band in the small window can be and still show its disk chart. */
    static final int SLIM_WITH_DISK=600;
    private final HostMonitor monitor;
    private final boolean slim;
    private final Ui.Text busy=Ui.text("",2,Font.BOLD),unit=Ui.muted("busy",-1),others=Ui.muted("",-1),disk=Ui.muted("",-1);
    private final Ui.Pill pill=new Ui.Pill(false);
    private final HostDialog.Note problem=new HostDialog.Note();
    private final Ui.Button again;
    private final JPanel trouble=Ui.clear(new BorderLayout(12,0)),body;
    private final HistoryChart cpuChart,diskChart;

    HostStrip(HostMonitor monitor,BooleanSupplier rescale,boolean slim,Runnable edit,Runnable retry) {
        super(new BorderLayout()); this.monitor=monitor; this.slim=slim; setOpaque(false);
        cpuChart=new HistoryChart(monitor,HistoryChart.Kind.CPU,rescale,slim ? 106 : 170);
        diskChart=new HistoryChart(monitor,HistoryChart.Kind.DISK,rescale,slim ? 106 : 170);
        if(slim) busy.setFont(Ui.font(0,Font.BOLD));
        JPanel now=Ui.row(6,busy,unit,pill);
        String beside=monitor.host.login()+(monitor.host.comment()==null ? "" : " \u00b7 "+monitor.host.comment());
        JPanel heading=Ui.heading(Ui.text(monitor.name(),slim ? 0 : 1,Font.BOLD),slim ? null : Ui.muted(beside,-1),slim ? now : Ui.row(18,others,now));
        problem.setRows(1); problem.setBorder(Ui.pad(6,0,0,0));
        again=new Ui.Button("Try again",null,Ui.Kind.PLAIN,retry);
        trouble.setBorder(Ui.pad(4,0,0,0)); trouble.add(problem,BorderLayout.CENTER); trouble.add(Ui.row(8,again,new Ui.Button("Edit\u2026",null,Ui.Kind.PLAIN,edit)),BorderLayout.EAST);
        JPanel holder=slim ? new Ui.Surface(new BorderLayout(0,8),()->Theme.now().card(),"b") : new Ui.Card(new BorderLayout(0,12));
        body=Ui.clear(new Ui.Pair(.5,24,slim ? SLIM_WITH_DISK-28 : 560));
        if(slim) {
            holder.setBorder(Ui.pad(11,14,11,14));
            JPanel left=Ui.clear(new BorderLayout(0,8)),right=Ui.clear(new BorderLayout(0,8));
            left.add(heading,BorderLayout.NORTH); left.add(cpuChart,BorderLayout.CENTER);
            right.add(Ui.heading(Ui.muted("Disk I/O",0),null,disk),BorderLayout.NORTH); right.add(diskChart,BorderLayout.CENTER);
            body.add(left); body.add(right); holder.add(body,BorderLayout.CENTER); holder.add(trouble,BorderLayout.SOUTH);
        } else {
            JPanel left=Ui.clear(new BorderLayout(0,8)),right=Ui.clear(new BorderLayout(0,8));
            left.add(Ui.muted("CPU",-1),BorderLayout.NORTH); left.add(cpuChart,BorderLayout.CENTER);
            right.add(Ui.heading(Ui.muted("Disk I/O, MB a second",-1),null,disk),BorderLayout.NORTH); right.add(diskChart,BorderLayout.CENTER);
            body.add(left); body.add(right);
            JPanel top=Ui.clear(new BorderLayout()); top.add(heading,BorderLayout.NORTH); top.add(trouble,BorderLayout.CENTER);
            holder.add(top,BorderLayout.NORTH); holder.add(body,BorderLayout.CENTER);
        }
        add(holder); update();
    }

    void update() {
        Sample sample=monitor.sample(); boolean measured=sample!=null,failing=!monitor.message().isEmpty();
        busy.setText(measured ? HistoryChart.Kind.CPU.say(sample.busy()) : ""); unit.setVisible(measured);
        others.setText(measured ? "Memory "+HistoryChart.Kind.MEMORY.say(sample.memory())+"   Run queue "+HistoryChart.Kind.QUEUE.say(sample.runQueue()) : "");
        disk.setText(measured ? HistoryChart.number(Math.round((sample.read()+sample.write())*10)/10d)+" MB/s" : "");
        pill.setVisible(!measured); Status.show(pill,monitor);
        problem.say(monitor.message(),true); trouble.setVisible(failing); again.setVisible(monitor.canRetry());
        // Without any figures there's nothing to chart, so a host that won't connect takes only a line or two.
        boolean room=!failing || !monitor.points().isEmpty();
        cpuChart.setVisible(room); if(slim) body.getComponent(1).setVisible(room); else body.setVisible(room);
        cpuChart.repaint(); diskChart.repaint(); revalidate();
    }

    /** The words for a host's state, the same wherever it's shown. */
    static final class Status {
        private Status() { }
        static void show(Ui.Pill pill,HostMonitor monitor) {
            switch(monitor.state()) {
                case CONNECTED -> pill.show(Ui.Tone.GOOD,"Connected");
                case CONNECTING -> pill.show(Ui.Tone.QUIET,"Connecting");
                case RETRYING -> pill.show(Ui.Tone.BAD,"No answer");
                case STOPPED -> pill.show(Ui.Tone.BAD,"Stopped");
            }
        }
        static String line(HostMonitor monitor) {
            Sample sample=monitor.sample(); String cores=monitor.facts().coresText();
            if(sample!=null) return HistoryChart.Kind.CPU.say(sample.busy())+" busy"+(cores.isEmpty() ? "" : " \u00b7 "+cores);
            return switch(monitor.state()) {
                case CONNECTED -> "Waiting for figures"; case CONNECTING -> "Connecting";
                case RETRYING -> "Trying again ("+monitor.nextTry()+" of "+RetryPolicy.ATTEMPTS+")"; case STOPPED -> "Not trying any more";
            };
        }
    }
}
