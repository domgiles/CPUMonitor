package com.dom.cpumonitor;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.function.*;

/** One kind of figure for a host over the last few minutes, stacked. Point at it to read a moment. */
final class HistoryChart extends Ui.Drawn {
    record Series(String name,ToDoubleFunction<Sample> value) { }
    /** What a chart shows, and how its axis behaves. */
    enum Kind {
        CPU("CPU","share of the whole machine","%",100,"Busy",Sample::busy,
            new Series("User",Sample::user),new Series("System",Sample::system),new Series("I/O wait",Sample::ioWait),new Series("Stolen",Sample::stolen)),
        DISK("Disk I/O","MB a second"," MB/s",0,"Together",sample->sample.read()+sample.write(),new Series("Read",Sample::read),new Series("Write",Sample::write)),
        MEMORY("Memory","in use, leaving out file cache","%",100,null,null,new Series("Memory in use",Sample::memory)),
        QUEUE("Run queue","threads that want a CPU","",0,null,null,new Series("Running",Sample::runQueue),new Series("Blocked",Sample::blocked)),
        SWAP("Swapping","MB a second"," MB/s",0,"Together",sample->sample.swapIn()+sample.swapOut(),new Series("Swapped in",Sample::swapIn),new Series("Swapped out",Sample::swapOut));
        final String title,note,unit,totalName; final double fixed; final ToDoubleFunction<Sample> total; final List<Series> series;
        Kind(String title,String note,String unit,double fixed,String totalName,ToDoubleFunction<Sample> total,Series... series) {
            this.title=title; this.note=note; this.unit=unit; this.fixed=fixed; this.totalName=totalName; this.total=total; this.series=List.of(series);
        }
        /** The parts with anything in them, or the usual ones when it's all quiet. */
        Set<String> shown(Collection<HostMonitor> monitors) {
            Set<String> shown=new HashSet<>();
            for(Series part:series) {
                boolean rare=part.name.equals("Stolen"); // Only virtual machines short of CPU ever see it.
                for(HostMonitor monitor:monitors) for(HostMonitor.Point point:monitor.points()) {
                    double value=part.value.applyAsDouble(point.sample()); if(rare ? value>=.05 : !Double.isNaN(value)) shown.add(part.name);
                }
            }
            return shown;
        }
        String say(double value) { return Double.isNaN(value) ? "\u2013" : (fixed>0 ? String.format("%.0f",value) : number(Math.round(value*10)/10d))+unit; }
    }
    private static final long[] TIME_STEPS={10_000,15_000,30_000,60_000,120_000,300_000,600_000};
    private static final long SHORTEST=60_000;
    private final HostMonitor monitor;
    private final Kind kind;
    private final BooleanSupplier rescale;
    private double peak;
    private int pointer=-1;

    /** @param rescale true to fit the axis to what's on show; false to keep room for the highest value so far */
    HistoryChart(HostMonitor monitor,Kind kind,BooleanSupplier rescale,int height) {
        this.monitor=monitor; this.kind=kind; this.rescale=rescale;
        setPreferredSize(new Dimension(300,height)); setMinimumSize(new Dimension(140,70));
        MouseAdapter hover=new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent event) { pointer=event.getX(); repaint(); }
            @Override public void mouseExited(MouseEvent event) { pointer=-1; repaint(); }
        };
        addMouseListener(hover); addMouseMotionListener(hover);
        getAccessibleContext().setAccessibleName(monitor.name()+": "+kind.title+", "+kind.note);
    }

    /** A round step giving at most the number of gridlines asked for. */
    static double step(double top,int lines) {
        double raw=top/Math.max(1,lines),power=Math.pow(10,Math.floor(Math.log10(raw)));
        for(double multiple:new double[]{1,2,5}) if(multiple*power>=raw*.999999) return multiple*power;
        return 10*power;
    }
    /** The cores stay on the axis unless the queue is so short beside them that it would be flattened. */
    static boolean showCores(int cores,double load) { return cores>0 && cores<=Math.max(1,load)*4; }
    static String number(double value) {
        if(Math.abs(value-Math.rint(value))<1e-9) return String.format("%,.0f",value);
        return value<.1 ? String.format("%.2f",value) : String.format("%,.1f",value);
    }
    private double stack(Sample sample) { double total=0; for(Series part:kind.series) total+=Sample.or0(part.value.applyAsDouble(sample)); return total; }

    @Override protected void paintComponent(Graphics graphics) {
        Graphics2D g=Ui.smooth(graphics); Theme.Palette p=Theme.now();
        g.setFont(Ui.font(-2,Font.PLAIN)); FontMetrics metrics=g.getFontMetrics();
        List<HostMonitor.Point> points=new ArrayList<>(monitor.points());
        double load=0; for(HostMonitor.Point point:points) load=Math.max(load,stack(point.sample()));
        peak=Math.max(peak,load); double tallest=rescale.getAsBoolean() ? load : peak;
        int cores=kind==Kind.QUEUE ? monitor.facts().cores() : 0; boolean line=showCores(cores,tallest);
        String coreLabel=monitor.facts().coresText();
        int right=cores>0 ? metrics.stringWidth((line ? "" : "\u2191 ")+coreLabel)+8 : 4;
        int top=metrics.getAscent()/2+1,bottom=getHeight()-metrics.getHeight()-6,lines=Math.max(2,Math.min(5,(bottom-top)/28));
        double wanted=Math.max(1,Math.max(tallest,line ? cores : 0))*1.08;
        double step=kind.fixed>0 ? (lines>=4 ? 25 : 50) : step(wanted,lines),ceiling=kind.fixed>0 ? kind.fixed : Math.ceil(wanted/step-1e-9)*step;
        String suffix=kind.fixed>0 ? "%" : "";
        int left=0; for(double v=0;v<=ceiling+step/2;v+=step) left=Math.max(left,metrics.stringWidth(number(v)+suffix));
        left+=8;
        Rectangle plot=new Rectangle(left,top,getWidth()-left-right,bottom-top);
        if(plot.width<40 || plot.height<20) { g.dispose(); return; }
        for(double v=0;v<=ceiling+step/2;v+=step) {
            int y=(int)Math.round(y(v,ceiling,plot)); String label=number(v)+suffix;
            g.setColor(p.line()); g.drawLine(plot.x,y,plot.x+plot.width,y);
            g.setColor(p.muted()); g.drawString(label,plot.x-8-metrics.stringWidth(label),y+metrics.getAscent()/2-1);
        }
        if(points.isEmpty()) {
            String waiting=switch(monitor.state()) { case CONNECTED -> "Waiting for the first figures"; case CONNECTING -> "Connecting\u2026"; default -> "No figures yet"; };
            g.setColor(p.muted()); g.drawString(waiting,plot.x+(plot.width-metrics.stringWidth(waiting))/2,plot.y+plot.height/2);
            g.dispose(); return;
        }
        long latest=points.get(points.size()-1).time(),span=Math.max(SHORTEST,latest-points.get(0).time()),earliest=latest-span;
        times(g,metrics,plot,earliest,latest,span);
        for(int start=0;start<points.size();) {
            int end=start+1; while(end<points.size() && !points.get(end).afterGap()) end++;
            bands(g,points.subList(start,end),earliest,span,ceiling,plot); start=end;
        }
        if(cores>0) {
            int y=line ? (int)Math.round(y(cores,ceiling,plot)) : plot.y;
            g.setColor(p.text());
            if(line) {
                Stroke solid=g.getStroke();
                g.setStroke(new BasicStroke(1.4f,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER,10,new float[]{5,4},0));
                g.drawLine(plot.x,y,plot.x+plot.width,y); g.setStroke(solid);
            }
            g.drawString((line ? "" : "\u2191 ")+coreLabel,plot.x+plot.width+6,y+metrics.getAscent()/2-1);
        }
        if(pointer>=plot.x && pointer<=plot.x+plot.width) readout(g,metrics,points,plot,earliest,span);
        g.dispose();
    }
    private static double y(double value,double ceiling,Rectangle plot) { return plot.y+plot.height-value/ceiling*plot.height; }
    private static double x(long time,long earliest,long span,Rectangle plot) { return plot.x+(time-earliest)/(double)span*plot.width; }

    private static void times(Graphics2D g,FontMetrics metrics,Rectangle plot,long earliest,long latest,long span) {
        long step=TIME_STEPS[TIME_STEPS.length-1];
        for(long candidate:TIME_STEPS) if(plot.width/((double)span/candidate)>=metrics.stringWidth("00:00:00")+24) { step=candidate; break; }
        SimpleDateFormat clock=new SimpleDateFormat("HH:mm:ss");
        g.setColor(Theme.now().muted());
        for(long time=(earliest/step+1)*step;time<=latest;time+=step) {
            String label=clock.format(new Date(time)); int width=metrics.stringWidth(label),x=(int)x(time,earliest,span,plot)-width/2;
            if(x>=plot.x && x+width<=plot.x+plot.width) g.drawString(label,x,plot.y+plot.height+metrics.getAscent()+5);
        }
    }
    private void bands(Graphics2D g,List<HostMonitor.Point> run,long earliest,long span,double ceiling,Rectangle plot) {
        Shape clip=g.getClip(); g.clip(new Rectangle(plot.x,plot.y,plot.width+1,plot.height));
        double[] base=new double[run.size()];
        for(Series part:kind.series) {
            double[] values=run.stream().mapToDouble(point->Sample.or0(part.value.applyAsDouble(point.sample()))).toArray();
            if(Arrays.stream(values).noneMatch(value->value>0)) continue;
            Path2D band=new Path2D.Double();
            for(int i=0;i<values.length;i++) {
                double x=x(run.get(i).time(),earliest,span,plot),y=y(base[i]+values[i],ceiling,plot);
                if(i==0) band.moveTo(x,y); else band.lineTo(x,y);
            }
            for(int i=values.length-1;i>=0;i--) band.lineTo(x(run.get(i).time(),earliest,span,plot),y(base[i],ceiling,plot));
            band.closePath();
            g.setColor(Theme.series(part.name)); g.fill(band);
            g.setColor(Theme.now().card()); g.setStroke(new BasicStroke(1)); g.draw(band); // A hairline keeps neighbouring bands apart.
            for(int i=0;i<base.length;i++) base[i]+=values[i];
        }
        g.setClip(clip);
    }
    private void readout(Graphics2D g,FontMetrics metrics,List<HostMonitor.Point> points,Rectangle plot,long earliest,long span) {
        HostMonitor.Point nearest=points.get(0);
        for(HostMonitor.Point point:points)
            if(Math.abs(x(point.time(),earliest,span,plot)-pointer)<Math.abs(x(nearest.time(),earliest,span,plot)-pointer)) nearest=point;
        Theme.Palette p=Theme.now(); int at=(int)x(nearest.time(),earliest,span,plot);
        g.setStroke(new BasicStroke(1)); g.setColor(p.muted()); g.drawLine(at,plot.y,at,plot.y+plot.height);
        List<String[]> rows=new ArrayList<>(); int names=0,values=0;
        if(kind.total!=null) rows.add(new String[]{kind.totalName,kind.say(kind.total.applyAsDouble(nearest.sample())),null});
        for(int i=kind.series.size()-1;i>=0;i--) {
            Series part=kind.series.get(i); double value=part.value.applyAsDouble(nearest.sample());
            if(!Double.isNaN(value) && (value>0 || !part.name.equals("Stolen"))) rows.add(new String[]{part.name,kind.say(value),part.name});
        }
        for(String[] row:rows) { names=Math.max(names,metrics.stringWidth(row[0])); values=Math.max(values,metrics.stringWidth(row[1])); }
        String when=new SimpleDateFormat("HH:mm:ss").format(new Date(nearest.time()));
        int height=metrics.getHeight()+1,width=10+13+names+16+values+10,tall=8+height*(rows.size()+1)+6;
        int x=at+10+width>getWidth() ? Math.max(0,at-10-width) : at+10,y=Math.max(0,Math.min(plot.y+4,getHeight()-tall-1));
        g.setColor(p.card()); g.fillRoundRect(x,y,width,tall,10,10); g.setColor(p.border()); g.drawRoundRect(x,y,width-1,tall,10,10);
        int line=y+8+metrics.getAscent(); g.setColor(p.muted()); g.drawString(when,x+10,line);
        for(String[] row:rows) {
            line+=height;
            if(row[2]!=null) { g.setColor(Theme.series(row[2])); g.fillRoundRect(x+10,line-8,8,8,3,3); }
            g.setColor(p.text()); g.drawString(row[0],x+(row[2]==null ? 10 : 23),line); g.drawString(row[1],x+width-10-metrics.stringWidth(row[1]),line);
        }
    }
}
