package com.dom.cpumonitor;

import com.dom.cpumonitor.HistoryChart.Kind;
import java.awt.*;
import java.util.*;
import java.util.List;
import java.util.function.BooleanSupplier;
import javax.swing.*;

/** Everything about one host: its figures now, and a chart of each over the last few minutes. */
final class HostPage extends JPanel {
    private final HostMonitor monitor;
    private final Ui.Text machine=Ui.muted("",0);
    private final Ui.Figure busy=new Ui.Figure("CPU busy","User and system time, as a share of the whole machine"),
        wait=new Ui.Figure("I/O wait","Time CPUs sat idle with a disk request outstanding"),
        read=new Ui.Figure("Disk read","Read from disk each second"),write=new Ui.Figure("Disk write","Written to disk each second"),
        memory=new Ui.Figure("Memory in use","Leaves out memory the system would give back, such as file cache"),
        queue=new Ui.Figure("Run queue","Threads running or waiting for a CPU"),
        swap=new Ui.Figure("Swap used","How much has been moved out of memory to disk");
    private final Map<Kind,HistoryChart> charts=new EnumMap<>(Kind.class);
    private final Map<Kind,Ui.Legend> legends=new EnumMap<>(Kind.class);
    private final HostDialog.Note problem=new HostDialog.Note();
    private final Ui.Card problemCard=new Ui.Card(new BorderLayout(12,0));
    private final Ui.Button again;

    HostPage(HostMonitor monitor,BooleanSupplier rescale,Runnable edit,Runnable remove,Runnable retry) {
        super(new BorderLayout()); this.monitor=monitor; setOpaque(false);
        Ui.Surface bar=new Ui.Surface(new BorderLayout(16,0),()->Theme.now().ground(),"b"); bar.setBorder(Ui.pad(5,26,6,12));
        bar.add(machine,BorderLayout.CENTER);
        bar.add(Ui.row(2,new Ui.Button("Edit\u2026",new Ui.Glyph(Ui.Shape16.EDIT),Ui.Kind.TOOL,edit),
            new Ui.Button("Remove\u2026",new Ui.Glyph(Ui.Shape16.REMOVE),Ui.Kind.REMOVE,remove)),BorderLayout.EAST);
        add(bar,BorderLayout.NORTH);

        Ui.Surface figures=new Ui.Surface(new GridLayout(1,0,12,0),()->Theme.now().panel(),"b"); figures.setBorder(Ui.pad(11,26,12,26));
        for(Ui.Figure figure:figures()) figures.add(figure);
        problem.setRows(1); again=new Ui.Button("Try again",null,Ui.Kind.PLAIN,retry); problem.setBorder(Ui.pad(6,0,0,0));
        problemCard.add(problem,BorderLayout.CENTER); problemCard.add(Ui.row(0,again),BorderLayout.EAST);
        JPanel pairs=Ui.clear(new GridLayout(2,2,14,14));
        for(Kind kind:List.of(Kind.DISK,Kind.MEMORY,Kind.QUEUE,Kind.SWAP)) pairs.add(card(kind,rescale,92));
        JPanel charts=Ui.clear(new BorderLayout(0,14)); charts.add(card(Kind.CPU,rescale,150),BorderLayout.CENTER); charts.add(pairs,BorderLayout.SOUTH);
        JPanel body=new Body(); body.setBorder(Ui.pad(16,16,16,16)); body.add(problemCard,BorderLayout.NORTH); body.add(charts,BorderLayout.CENTER);
        JPanel view=Ui.clear(new BorderLayout()); view.add(figures,BorderLayout.NORTH); view.add(Ui.scroll(body,()->Theme.now().ground()),BorderLayout.CENTER);
        add(view,BorderLayout.CENTER); update();
    }
    private List<Ui.Figure> figures() { return List.of(busy,wait,read,write,memory,queue,swap); }
    private Ui.Card card(Kind kind,BooleanSupplier rescale,int height) {
        HistoryChart chart=new HistoryChart(monitor,kind,rescale,height); Ui.Legend legend=new Ui.Legend(true); charts.put(kind,chart); legends.put(kind,legend);
        JPanel title=Ui.clear(new BorderLayout(16,0));
        // A single part needs no key: the title already says what it is.
        title.add(Ui.heading(Ui.text(kind.title,1,Font.BOLD),Ui.muted(kind.note,-1),null),kind.series.size()>1 ? BorderLayout.WEST : BorderLayout.CENTER);
        if(kind.series.size()>1) title.add(legend,BorderLayout.CENTER);
        Ui.Card card=new Ui.Card(new BorderLayout(0,12)); card.add(title,BorderLayout.NORTH); card.add(chart,BorderLayout.CENTER); return card;
    }
    /** Fills the space there is, with the CPU chart giving way first, and scrolls once it can't get any shorter. */
    private static final class Body extends JPanel implements Scrollable {
        Body() { super(new BorderLayout(0,14)); setOpaque(false); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle visible,int orientation,int direction) { return 18; }
        public int getScrollableBlockIncrement(Rectangle visible,int orientation,int direction) { return visible.height; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return getParent().getHeight()>=getPreferredSize().height-60; }
    }
    HistoryChart chart(Kind kind) { return charts.get(kind); }

    void update() {
        problemCard.setVisible(!monitor.message().isEmpty()); problem.say(monitor.message(),true); again.setVisible(monitor.canRetry());
        String known=monitor.facts().summary(); machine.setText(known.isEmpty() ? Objects.requireNonNullElse(monitor.host.comment(),"") : known); machine.setToolTipText(known.isEmpty() ? null : known);
        Sample now=monitor.sample();
        if(now==null) for(Ui.Figure figure:figures()) figure.show("\u2013","");
        else {
            String cores=monitor.facts().coresText(),total=monitor.facts().memoryText();
            percent(busy,now.busy(),cores.isEmpty() ? "" : "of "+cores); percent(wait,now.ioWait(),""); rate(read,now.read()); rate(write,now.write());
            percent(memory,now.memory(),total.isEmpty() ? "" : "of "+total);
            queue.show(Kind.QUEUE.say(now.runQueue()),Sample.or0(now.blocked())>0 ? Kind.QUEUE.say(now.blocked())+" blocked" : "");
            double used=now.swapUsedMb();
            if(Double.isNaN(used)) swap.show("\u2013",""); else if(used>=1024) swap.show(HistoryChart.number(Math.round(used/102.4)/10d),"GB"); else swap.show(HistoryChart.number(Math.round(used)),"MB");
        }
        legends.forEach((kind,legend)->legend.show(kind.shown(List.of(monitor)))); charts.values().forEach(Component::repaint);
    }
    private static void percent(Ui.Figure figure,double value,String unit) { figure.show(Kind.CPU.say(value),Double.isNaN(value) ? "" : unit); }
    private static void rate(Ui.Figure figure,double value) { figure.show(HistoryChart.number(Math.round(value*10)/10d),"MB/s"); }
}
