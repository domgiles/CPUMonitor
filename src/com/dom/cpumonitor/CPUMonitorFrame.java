package com.dom.cpumonitor;

import java.awt.*;
import java.awt.event.*;
import java.io.PrintWriter;
import java.nio.file.Path;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.ToDoubleFunction;
import java.util.logging.*;
import javax.swing.*;

/**
 * The main window: a header, the hosts down the left, and either all of them or one of them on the right.
 * The same window shrinks to a small one for a corner of the screen.
 */
public final class CPUMonitorFrame extends JFrame {
    enum Corner {
        TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT;
        /** The corner named on the command line, such as bottom-right. */
        static Corner named(String name) throws ConfigurationException {
            for(Corner corner:values()) if(corner.name().equals(name.trim().toUpperCase(Locale.ROOT).replace('-','_'))) return corner;
            throw new ConfigurationException("Unknown corner '"+name+"'. Use top-left, top-right, bottom-left or bottom-right.");
        }
    }
    private static final Logger logger=Logger.getLogger(CPUMonitorFrame.class.getName());
    private static final Dimension FULL=new Dimension(1240,840);

    private final Preference preferences=new Preference();
    private final HostsFile store;
    private final AppSettings settings;
    private final HostMonitor.Factory factory;
    private final WorkerGroup workers=new WorkerGroup();
    private final RecordingWorker recording;
    private final List<HostMonitor> monitors=new CopyOnWriteArrayList<>();
    /** Removed from the display, but still closing their connections. */
    private final List<HostMonitor> leaving=new CopyOnWriteArrayList<>();
    private final Map<HostMonitor,HostPage> pages=new HashMap<>();
    private final Map<HostMonitor,HostStrip> cards=new HashMap<>(),bands=new HashMap<>();
    private final Map<HostMonitor,Entry> entries=new HashMap<>();
    private final javax.swing.Timer timer;
    private Theme.Appearance appearance;
    private boolean systemDark,started;
    private Runnable exitAfterShutdown=()->{};
    private volatile boolean shutdownRequested;

    private HostMonitor selected;
    private boolean small;
    private Corner corner=Corner.BOTTOM_RIGHT;
    private Rectangle fullBounds;
    private Path recordingFile;
    private long recordingSince;

    private final JPanel full=Ui.clear(new BorderLayout()),smallView=Ui.clear(new BorderLayout());
    private final Header header=new Header(),smallHeader=new Header(true);
    private final Ui.Column list=new Ui.Column(4),strips=new Ui.Column(14),slim=new Ui.Column(0);
    private final Ui.Text count=Ui.muted("",-1),updated=Ui.muted("",-1),aside=Ui.muted("",-1);
    private final Ui.Legend legend=new Ui.Legend(true),smallLegend=new Ui.Legend(false);
    private final Ui.Surface key=new Ui.Surface(new BorderLayout(20,0),()->Theme.now().panel(),"b");
    /** Across every host that's answering; only shown when there's more than one. */
    private final Ui.Surface totals=new Ui.Surface(new GridLayout(1,0,12,0),()->Theme.now().panel(),"b");
    private final Ui.Figure averageBusy=new Ui.Figure("Average CPU busy","Each host counts the same, whatever its size"),averageUser=new Ui.Figure("Average user","Time running programs"),
        averageSystem=new Ui.Figure("Average system","Time in the operating system"),averageWait=new Ui.Figure("Average I/O wait","Hosts that don\u2019t report it are left out"),
        totalRead=new Ui.Figure("Total disk read","All hosts together"),totalWrite=new Ui.Figure("Total disk write","All hosts together");
    private final JPanel stage=Ui.clear(new BorderLayout()),everything=Ui.clear(new BorderLayout()),empty=empty(),smallEmpty=empty();
    private final Entry allHosts=new Entry(null);

    CPUMonitorFrame(HostsFile.Contents configuration,HostsFile store,AppSettings settings,boolean systemDark) { this(configuration,store,settings,systemDark,null); }
    /** @param factory null for the real thing: hosts reached over SSH */
    CPUMonitorFrame(HostsFile.Contents configuration,HostsFile store,AppSettings settings,boolean systemDark,HostMonitor.Factory factory) {
        this.store=store; this.settings=settings; this.systemDark=systemDark; this.appearance=settings.appearance();
        this.factory=factory!=null ? factory : host->new HostMonitor(host,new HostPoller(host,preferences::refreshSeconds));
        setTitle(configuration.title()); setIconImages(Ui.Mark.images());
        buildFull(); buildSmall();
        Ui.Surface content=new Ui.Surface(new BorderLayout(),()->Theme.now().ground(),""); setContentPane(content); content.add(full);
        content.setFocusable(true); // Opens without a button already picked out.
        for(Host host:configuration.hosts()) add(this.factory.create(host));
        arrange(); select(null); // Also when there are none, to invite the first.
        recording=new RecordingWorker(Path.of("."),()->500,this::writeRecordingSamples,new RecordingListener());
        workers.add("cpumonitor-recording",recording);
        timer=new javax.swing.Timer(500,event->refresh());
        addWindowListener(new WindowAdapter() { @Override public void windowActivated(WindowEvent event) { followSystem(); } });
        slim.addComponentListener(new ComponentAdapter() { @Override public void componentResized(ComponentEvent event) { showSeries(); } });
        addComponentListener(new ComponentAdapter() { @Override public void componentResized(ComponentEvent event) { fit(getWidth()); } });
        setSize(FULL); setMinimumSize(new Dimension(900,560)); Theme.decorate(this);
    }

    void fit(int width) { header.fit(width); smallHeader.fit(width); showSeries(); }

    // -- Lifecycle ------------------------------------------------------------

    /** Only the standalone entry point owns JVM termination; embedded frames still just dispose. */
    void exitApplicationOnClose() { exitAfterShutdown=()->System.exit(0); }
    void startMonitoring() {
        started=true; workers.start();
        for(HostMonitor monitor:monitors) monitor.start();
        timer.start(); refresh();
    }
    /** Also used by the JVM shutdown hook. Do not call on the Swing event thread. */
    void shutdownMonitoring() {
        recording.close(); requestStop();
        for(HostMonitor monitor:monitors) monitor.close();
        for(HostMonitor monitor:leaving) monitor.close();
        workers.close();
    }
    /** Every worker is told to stop before any is waited for. */
    private void requestStop() { for(HostMonitor monitor:monitors) monitor.requestStop(); workers.requestStop(); }
    /** Stop first, then wait away from the Swing event thread. Also handles programmatic disposal. */
    @Override public void dispose() {
        synchronized(this) {
            if(!shutdownRequested) {
                shutdownRequested=true; timer.stop(); requestStop();
                Thread shutdown=new Thread(new ApplicationShutdown(this::shutdownMonitoring,exitAfterShutdown),"cpumonitor-shutdown");
                shutdown.setDaemon(false); shutdown.start();
            }
        }
        for(Window window:getOwnedWindows()) window.dispose();
        super.dispose();
    }

    // -- Hosts ------------------------------------------------------------

    List<HostMonitor> monitors() { return List.copyOf(monitors); }
    private void add(HostMonitor monitor) { insert(monitor,monitors.size()); }
    private void insert(HostMonitor monitor,int index) {
        monitors.add(index,monitor);
        entries.put(monitor,new Entry(monitor));
        pages.put(monitor,new HostPage(monitor,preferences::isRescaling,()->edit(monitor),()->askToRemove(monitor),()->retry(monitor)));
        cards.put(monitor,new HostStrip(monitor,preferences::isRescaling,false,()->edit(monitor),()->retry(monitor)));
        bands.put(monitor,new HostStrip(monitor,preferences::isRescaling,true,()->edit(monitor),()->retry(monitor)));
        if(started && !shutdownRequested) monitor.start();
        arrange();
    }
    /** Takes a host off the display. Its worker stops at once; its connection closes in the background. */
    private int drop(HostMonitor monitor) {
        int index=monitors.indexOf(monitor);
        if(index<0) return monitors.size();
        leaving.add(monitor); monitors.remove(monitor); monitor.requestStop();
        for(Map<HostMonitor,?> parts:List.of(entries,pages,cards,bands)) parts.remove(monitor);
        new Thread(()->{ monitor.close(); leaving.remove(monitor); },"cpumonitor-remove").start();
        return index;
    }
    void addHost(Host host) {
        if(shutdownRequested) return;
        HostMonitor monitor=factory.create(host); add(monitor); select(monitor); refresh();
    }
    void replaceHost(HostMonitor previous,Host host) {
        if(shutdownRequested) return;
        int index=drop(previous); HostMonitor monitor=factory.create(host); insert(monitor,index);
        select(selected==null ? null : monitor); refresh(); // Edited from the view of all hosts, it stays there.
    }
    void removeHost(HostMonitor monitor) {
        drop(monitor); arrange(); if(selected==monitor) select(null); refresh();
    }
    private boolean taken(String name) { return monitors.stream().anyMatch(monitor->name.equals(monitor.name())); }
    private void askToAdd() {
        new HostDialog(this,null,false,store.file(),this::taken,store::add,this::addHost).setVisible(true);
    }
    private void edit(HostMonitor monitor) {
        new HostDialog(this,monitor.host,monitor.keyChanged(),store.file(),this::taken,entry->store.replace(monitor.host,entry),entry->replaceHost(monitor,entry)).setVisible(true);
    }
    private void askToRemove(HostMonitor monitor) {
        String where=" and from "+store.file().getFileName();
        Object[] choices={"Remove","Cancel"};
        int choice=JOptionPane.showOptionDialog(this,"Remove "+monitor.name()+" from the display"+where+"?\nThe host itself isn\u2019t affected.",
            "Remove a host",JOptionPane.YES_NO_OPTION,JOptionPane.PLAIN_MESSAGE,null,choices,choices[1]);
        if(choice!=0) return;
        new SwingWorker<Void,Void>() {
            @Override protected Void doInBackground() throws Exception { store.remove(monitor.host); return null; }
            @Override protected void done() {
                try { get(); removeHost(monitor); }
                catch(InterruptedException e) { Thread.currentThread().interrupt(); }
                catch(java.util.concurrent.ExecutionException e) {
                    ErrorReporter.report(logger,Level.SEVERE,"Unable to remove the host",e.getCause());
                    JOptionPane.showMessageDialog(CPUMonitorFrame.this,monitor.name()+" wasn\u2019t removed.\n"+ErrorReporter.describe(e.getCause()),"Remove a host",JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // -- What's on show -------------------------------------------------------

    private void buildFull() {
        Ui.Surface side=new Ui.Surface(new BorderLayout(),()->Theme.now().panel(),"r"); side.setPreferredSize(new Dimension(264,100)); side.setBorder(Ui.pad(0,0,0,1));
        JPanel title=Ui.heading(Ui.text("Hosts",1,Font.BOLD),null,count); title.setBorder(Ui.pad(16,24,10,24)); side.add(title,BorderLayout.NORTH);
        list.setBorder(Ui.pad(0,12,12,13)); side.add(Ui.scroll(list,()->Theme.now().panel()),BorderLayout.CENTER);
        JPanel foot=Ui.clear(new BorderLayout()); foot.setBorder(Ui.pad(8,14,10,14));
        foot.add(new Ui.Button("Add host\u2026",new Ui.Glyph(Ui.Shape16.PLUS),Ui.Kind.LINK,this::askToAdd),BorderLayout.WEST);
        Ui.Surface rule=new Ui.Surface(new BorderLayout(),()->Theme.now().panel(),"t"); rule.add(foot); side.add(rule,BorderLayout.SOUTH);

        key.setBorder(Ui.pad(13,18,14,18));
        key.add(Ui.text("CPU and disk I/O",0,Font.BOLD),BorderLayout.WEST);
        key.add(legend,BorderLayout.CENTER);
        strips.setBorder(Ui.pad(16,16,16,16));
        for(Ui.Figure figure:List.of(averageBusy,averageUser,averageSystem,averageWait,totalRead,totalWrite)) totals.add(figure);
        totals.setBorder(Ui.pad(11,18,12,18));
        JPanel top=Ui.clear(new BorderLayout()); top.add(totals,BorderLayout.NORTH); top.add(key,BorderLayout.CENTER);
        everything.add(top,BorderLayout.NORTH); everything.add(Ui.scroll(strips,()->Theme.now().ground()),BorderLayout.CENTER);

        Ui.Surface status=new Ui.Surface(new BorderLayout(16,0),()->Theme.now().panel(),"t"); status.setBorder(Ui.pad(7,18,7,18));
        status.add(updated,BorderLayout.CENTER); status.add(aside,BorderLayout.EAST);
        full.add(header,BorderLayout.NORTH); full.add(side,BorderLayout.WEST); full.add(stage,BorderLayout.CENTER); full.add(status,BorderLayout.SOUTH);
    }
    private void buildSmall() {
        JPanel key=Ui.clear(new BorderLayout()); key.setBorder(Ui.pad(9,14,9,14)); key.add(smallLegend);
        smallView.add(smallHeader,BorderLayout.NORTH); smallView.add(Ui.scroll(slim,()->Theme.now().ground()),BorderLayout.CENTER); smallView.add(key,BorderLayout.SOUTH);
    }
    private JPanel empty() {
        Ui.Card card=new Ui.Card(new BorderLayout(0,8));
        card.add(Ui.text("No hosts yet",3,Font.BOLD),BorderLayout.NORTH);
        card.add(Ui.muted("Add one to see how hard it\u2019s working.",0),BorderLayout.CENTER);
        card.add(Ui.row(0,new Ui.Button("Add host\u2026",null,Ui.Kind.PRIMARY,this::askToAdd)),BorderLayout.SOUTH);
        return card;
    }
    /** Lays the hosts out again after one comes or goes. */
    private void arrange() {
        list.removeAll(); strips.removeAll(); slim.removeAll();
        list.add(allHosts);
        for(HostMonitor monitor:monitors) { list.add(entries.get(monitor)); strips.add(cards.get(monitor)); slim.add(bands.get(monitor)); }
        if(monitors.isEmpty()) { strips.add(empty); slim.add(smallEmpty); }
        key.setVisible(!monitors.isEmpty()); totals.setVisible(monitors.size()>1); sum(); showSeries();
        if(monitors.isEmpty()) updated.setText("");
        for(JComponent changed:List.of(list,strips,slim)) { changed.revalidate(); changed.repaint(); }
    }
    /** Shows one host, or all of them for null. */
    void select(HostMonitor monitor) {
        selected=monitor; stage.removeAll(); stage.add(monitor==null ? everything : pages.get(monitor));
        allHosts.setSelected(monitor==null); entries.forEach((each,entry)->entry.setSelected(each==monitor));
        stage.revalidate(); stage.repaint(); describe();
    }
    HostPage page(HostMonitor monitor) { return pages.get(monitor); }

    private void update(HostMonitor monitor) { entries.get(monitor).update(); pages.get(monitor).update(); cards.get(monitor).update(); bands.get(monitor).update(); }
    /** Tries a host that had been given up on. */
    void retry(HostMonitor monitor) { if(!shutdownRequested && monitors.contains(monitor)) { monitor.retry(); update(monitor); describe(); } }
    /** Takes in new samples and redraws what changed. */
    void refresh() {
        boolean any=false;
        for(HostMonitor monitor:monitors) if(monitor.refresh(preferences.refreshSeconds())) {
            any=true; update(monitor);
        }
        if(any) {
            showSeries(); sum();
            monitors.stream().map(HostMonitor::sample).filter(Objects::nonNull).mapToLong(Sample::time).max().ifPresent(time->
                updated.setText("Updated "+LocalTime.ofInstant(Instant.ofEpochMilli(time),ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm:ss"))));
        }
        describe();
    }
    private void showSeries() {
        Set<String> series=HistoryChart.Kind.CPU.shown(monitors); Set<String> cpu=new HashSet<>(series);
        series.addAll(HistoryChart.Kind.DISK.shown(monitors)); legend.show(series);
        smallLegend.show(slim.getWidth()>0 && slim.getWidth()<HostStrip.SLIM_WITH_DISK ? cpu : series); // Only what there is room to draw.
    }
    private void sum() {
        List<Sample> now=monitors.stream().map(HostMonitor::sample).filter(Objects::nonNull).toList();
        percent(averageBusy,now,Sample::busy); percent(averageUser,now,Sample::user); percent(averageSystem,now,Sample::system); percent(averageWait,now,Sample::ioWait);
        total(totalRead,now,Sample::read); total(totalWrite,now,Sample::write);
    }
    private static void percent(Ui.Figure figure,List<Sample> now,ToDoubleFunction<Sample> value) {
        figure.show(HistoryChart.Kind.CPU.say(now.stream().mapToDouble(value).filter(each->!Double.isNaN(each)).average().orElse(Double.NaN)),"");
    }
    private static void total(Ui.Figure figure,List<Sample> now,ToDoubleFunction<Sample> value) {
        if(now.isEmpty()) figure.show("\u2013",""); else figure.show(HistoryChart.number(Math.round(now.stream().mapToDouble(value).sum()*10)/10d),"MB/s");
    }
    private void describe() {
        long connected=monitors.stream().filter(HostMonitor::connected).count(); int total=monitors.size();
        boolean connecting=monitors.stream().anyMatch(monitor->monitor.state()==Feed.State.CONNECTING);
        count.setText(total==0 ? "" : total+" \u00b7 "+connected+" connected"); allHosts.setVisible(total>0);
        Ui.Tone tone=connected>0 ? Ui.Tone.GOOD : connecting || total==0 ? Ui.Tone.QUIET : Ui.Tone.BAD;
        String status=total==0 ? "Not monitoring" : connected>0 ? "Monitoring \u00b7 "+connected+" of "+total : connecting ? "Connecting" : "No answer";
        header.status.show(tone,status); smallHeader.status.show(tone,total==0 ? "None" : connected+" of "+total);
        String file=store.file().getFileName().toString();
        String hosts=total+(total==1 ? " host" : " hosts");
        if(selected==null) header.name("All hosts",file+" \u00b7 "+hosts);
        else header.name(selected.name(),selected.host.login()+(selected.host.comment()==null ? "" : " \u00b7 "+selected.host.comment()));
        int seconds=preferences.refreshSeconds();
        String recorded=recordingFile==null ? null : recordingFile.getFileName()+" \u00b7 "+elapsed(System.currentTimeMillis()-recordingSince);
        aside.setText((recorded!=null ? "Recording to "+recorded+" \u00b7 every " : "Every ")+(seconds==1 ? "second" : seconds+" seconds"));
        aside.setToolTipText(recordingFile==null ? null : recordingFile.toAbsolutePath().normalize().toString());
        smallHeader.name("CPU Monitor",recorded!=null ? recorded : hosts);
    }
    static String elapsed(long millis) { long s=Math.max(0,millis)/1000; return String.format("%d:%02d:%02d",s/3600,s/60%60,s%60); }

    // -- The small window -----------------------------------------------------

    void setCorner(Corner corner) { this.corner=corner; }
    boolean isSmall() { return small; }
    /** Shrinks into a corner of the screen the window is on, or goes back to the size and place it had. */
    void setSmall(boolean small) {
        if(small==this.small) return;
        if(small && getExtendedState()!=NORMAL) setExtendedState(NORMAL);
        if(small) fullBounds=isShowing() ? getBounds() : null;
        this.small=small;
        getContentPane().removeAll(); getContentPane().add(small ? smallView : full);
        setMinimumSize(small ? new Dimension(420,200) : new Dimension(900,560));
        if(small) toCorner();
        else if(fullBounds!=null) setBounds(fullBounds);
        else { setSize(FULL); centre(); }
        revalidate(); repaint(); describe();
    }
    static Rectangle usable(GraphicsConfiguration screen) {
        Rectangle area=new Rectangle(screen.getBounds()); Insets edges=Toolkit.getDefaultToolkit().getScreenInsets(screen);
        area.x+=edges.left; area.y+=edges.top; area.width-=edges.left+edges.right; area.height-=edges.top+edges.bottom; return area;
    }
    /** Tall enough for three hosts; the rest scroll. */
    private void toCorner() {
        Rectangle area=usable(getGraphicsConfiguration()); Insets edges=getInsets();
        int rows=0; for(int i=0;i<Math.min(3,slim.getComponentCount());i++) rows+=slim.getComponent(i).getPreferredSize().height;
        int height=edges.top+edges.bottom+smallHeader.getPreferredSize().height+Math.max(110,rows)+38;
        setBounds(place(area,new Dimension(760,height),corner));
    }
    static Rectangle place(Rectangle area,Dimension wanted,Corner corner) {
        int gap=12,width=Math.min(wanted.width,area.width-2*gap),height=Math.min(wanted.height,area.height-2*gap);
        boolean left=corner==Corner.TOP_LEFT || corner==Corner.BOTTOM_LEFT,top=corner==Corner.TOP_LEFT || corner==Corner.TOP_RIGHT;
        return new Rectangle(left ? area.x+gap : area.x+area.width-gap-width,top ? area.y+gap : area.y+area.height-gap-height,width,height);
    }
    private void centre() {
        Rectangle area=usable(getGraphicsConfiguration()); int width=Math.min(getWidth(),area.width),height=Math.min(getHeight(),area.height);
        setBounds(area.x+(area.width-width)/2,area.y+(area.height-height)/2,width,height);
    }
    /** Opens the window, full size in the middle of the screen or small in its corner. */
    void open() {
        addNotify(); // The title bar's height is known from here on.
        if(small) toCorner(); else centre();
        setVisible(true); getContentPane().requestFocusInWindow();
    }

    // -- Appearance and preferences -------------------------------------------

    void setAppearance(Theme.Appearance appearance) {
        this.appearance=appearance; restyle(systemDark); followSystem();
        try { settings.setAppearance(appearance); }
        catch(Exception e) { ErrorReporter.report(logger,Level.WARNING,"The appearance won\u2019t be remembered",e); }
    }
    /** Applies the look everywhere, including the views that aren't in the window at the moment. */
    private void restyle(boolean dark) {
        Theme.apply(appearance,dark); header.look(); smallHeader.look();
        List<JComponent> views=new ArrayList<>(List.of(full,smallView,everything)); views.addAll(pages.values());
        for(JComponent view:views) if(SwingUtilities.getWindowAncestor(view)==null) SwingUtilities.updateComponentTreeUI(view);
    }
    /** Looks again at the system's setting when the window comes to the front. */
    private void followSystem() {
        if(appearance!=Theme.Appearance.SYSTEM) return;
        new SwingWorker<Boolean,Void>() {
            @Override protected Boolean doInBackground() { return Theme.systemIsDark(); }
            @Override protected void done() {
                try {
                    boolean dark=get();
                    if(dark==systemDark) return;
                    systemDark=dark;
                    if(appearance==Theme.Appearance.SYSTEM && !shutdownRequested) restyle(dark);
                } catch(InterruptedException e) { Thread.currentThread().interrupt(); }
                catch(java.util.concurrent.ExecutionException e) { ErrorReporter.report(logger,Level.FINE,"Unable to read the system appearance",e.getCause()); }
            }
        }.execute();
    }
    private void showPreferences() { new PreferencesFrame(this,preferences,appearance,this::setAppearance).setVisible(true); describe(); }

    // -- Recording ------------------------------------------------------------

    private void writeRecordingSamples(PrintWriter writer) {
        for(HostMonitor monitor:monitors) { Sample sample=monitor.feed.toRecord(); if(sample!=null) RecordingCsv.writeSample(writer,monitor.name(),sample); }
    }
    private void record() {
        header.record.setEnabled(false); smallHeader.record.setEnabled(false);
        try {
            if(recordingFile==null) for(HostMonitor monitor:monitors) monitor.feed.startRecording();
            if(recordingFile==null) recording.startRecording("cpu"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddMMMyyyyHHmmss",Locale.ENGLISH)));
            else recording.stopRecording();
        } catch(IllegalArgumentException | IllegalStateException error) {
            recordingState(recordingFile); ErrorReporter.report(logger,Level.SEVERE,"Unable to change recording state",error);
        }
    }
    private void recordingState(Path file) {
        if(file!=null && recordingFile==null) recordingSince=System.currentTimeMillis();
        recordingFile=file; header.recording(file!=null); smallHeader.recording(file!=null); describe();
    }
    private final class RecordingListener implements RecordingWorker.Listener {
        private void later(Runnable action) { SwingUtilities.invokeLater(()->{ if(!shutdownRequested) action.run(); }); }
        @Override public void started(Path file) { later(()->recordingState(file)); }
        @Override public void stopped() { later(()->recordingState(null)); }
        @Override public void failed(Exception error) {
            ErrorReporter.report(logger,Level.SEVERE,"Recording stopped",error);
            later(()->{ recordingState(null); JOptionPane.showMessageDialog(CPUMonitorFrame.this,ErrorReporter.describe(error),"Recording stopped",JOptionPane.ERROR_MESSAGE); });
        }
    }

    // -- Parts ----------------------------------------------------------------

    /** The bar across the top: the product, what's on show, how it's going, and the actions. */
    private final class Header extends Ui.Surface {
        private final boolean slim;
        private final Ui.Text title,subtitle;
        final Ui.Pill status;
        private final Ui.Button options,look,size;
        final Ui.Button record;
        private boolean narrow;
        Header() { this(false); }
        Header(boolean slim) {
            super(new BorderLayout(slim ? 12 : 16,0),()->Theme.now().panel(),"b"); this.slim=slim; setBorder(slim ? Ui.pad(8,14,9,14) : Ui.pad(12,18,13,18));
            title=Ui.text("",slim ? 0 : 1,Font.BOLD); subtitle=Ui.muted("",slim ? -2 : -1); status=new Ui.Pill(!slim);
            JPanel names=Ui.clear(new GridLayout(2,1,0,1)); names.add(title); names.add(subtitle);
            JLabel mark=new JLabel(new Ui.Mark(slim ? 26 : 28));
            add(slim ? mark : Ui.row(14,mark,Ui.text("CPU Monitor",4,Font.BOLD),Ui.separator()),BorderLayout.WEST);
            add(names,BorderLayout.CENTER);
            options=new Ui.Button("",new Ui.Glyph(Ui.Shape16.SLIDERS),Ui.Kind.TOOL,CPUMonitorFrame.this::showPreferences);
            look=new Ui.Button("",null,Ui.Kind.TOOL,()->setAppearance(Theme.now().dark() ? Theme.Appearance.WHITE : Theme.Appearance.BLACK));
            size=new Ui.Button("",new Ui.Glyph(slim ? Ui.Shape16.GROW : Ui.Shape16.SHRINK),Ui.Kind.TOOL,()->setSmall(!small));
            record=new Ui.Button("",null,Ui.Kind.PRIMARY,CPUMonitorFrame.this::record);
            JPanel actions=Ui.row(slim ? 0 : 4,options,look,size);
            add(slim ? Ui.row(10,status,actions,record) : Ui.row(14,status,Ui.separator(),actions,record),BorderLayout.EAST);
            recording(false); label();
        }
        void name(String title,String subtitle) { this.title.setText(title); this.subtitle.setText(subtitle); this.subtitle.setToolTipText(subtitle); }
        void look() { label(); }
        /** Drops the words from the tools when there isn't room for them. */
        void fit(int width) { boolean tight=width<(slim ? 620 : 1180); if(tight!=narrow) { narrow=tight; label(); recording(recordingFile!=null); } }
        private void label() {
            boolean words=!slim && !narrow,dark=Theme.now().dark();
            look.setIcon(new Ui.Glyph(dark ? Ui.Shape16.SUN : Ui.Shape16.MOON));
            name(options,words,"Preferences","Preferences");
            name(look,words,dark ? "White" : "Black",dark ? "Switch to white" : "Switch to black");
            name(size,words,"Small window",slim ? "Back to the full window" : "Shrink into a corner of the screen");
        }
        private void name(Ui.Button button,boolean words,String text,String tip) { button.setText(words ? text : ""); button.setToolTipText(tip); button.getAccessibleContext().setAccessibleName(tip); }
        void recording(boolean on) {
            record.setKind(on ? Ui.Kind.DANGER : Ui.Kind.PRIMARY); record.setIcon(new Ui.Glyph(on ? Ui.Shape16.STOP : Ui.Shape16.RECORD));
            record.setText(slim && narrow ? "" : on ? "Stop recording" : "Record"); record.setEnabled(true);
            record.setToolTipText(on ? "Finish the recording and close its file" : "Record every host\u2019s figures to a CSV file");
            record.getAccessibleContext().setAccessibleName(on ? "Stop recording" : "Record");
        }
    }

    /** A line in the list of hosts: a button, so it works from the keyboard too. */
    private final class Entry extends JToggleButton {
        private final HostMonitor monitor;
        private final Ui.Pill pill=new Ui.Pill(false);
        private final Ui.Text line=Ui.muted("",-1);
        Entry(HostMonitor monitor) {
            this.monitor=monitor; setLayout(new GridLayout(monitor==null ? 2 : 3,1,0,2)); setBorder(Ui.pad(9,12,9,10));
            Ui.Text name=Ui.text(monitor==null ? "All hosts" : monitor.name(),0,Font.BOLD);
            add(monitor==null ? name : Ui.heading(name,null,Ui.row(0,pill)));
            if(monitor!=null) {
                Ui.Text address=new Ui.Text(monitor.host.login(),()->Ui.mono(12),()->Theme.now().muted()); add(address);
                setToolTipText(monitor.host.login()); setComponentPopupMenu(menu());
                getInputMap().put(KeyStroke.getKeyStroke("DELETE"),"remove"); getInputMap().put(KeyStroke.getKeyStroke("BACK_SPACE"),"remove");
                getActionMap().put("remove",new AbstractAction() { @Override public void actionPerformed(ActionEvent event) { askToRemove(monitor); } });
            } else line.setText("CPU and disk for each");
            add(line); getAccessibleContext().setAccessibleName(monitor==null ? "All hosts" : monitor.name());
            addActionListener(event->select(monitor)); update();
        }
        private JPopupMenu menu() {
            JPopupMenu menu=new JPopupMenu(); JMenuItem again=new JMenuItem("Try again"),edit=new JMenuItem("Edit\u2026"),remove=new JMenuItem("Remove\u2026");
            edit.addActionListener(event->edit(monitor)); remove.addActionListener(event->askToRemove(monitor)); again.addActionListener(event->retry(monitor)); menu.add(again); menu.add(edit); menu.add(remove);
            menu.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
                @Override public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent event) { again.setEnabled(monitor.canRetry()); }
                @Override public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent event) { }
                @Override public void popupMenuCanceled(javax.swing.event.PopupMenuEvent event) { }
            });
            return menu;
        }
        void update() { if(monitor!=null) { HostStrip.Status.show(pill,monitor); line.setText(HostStrip.Status.line(monitor)); } }
        @Override public void updateUI() { setUI(new javax.swing.plaf.basic.BasicToggleButtonUI()); setContentAreaFilled(false); setOpaque(false); setFocusPainted(false); if(getComponentPopupMenu()!=null) SwingUtilities.updateComponentTreeUI(getComponentPopupMenu()); }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g=Ui.smooth(graphics); Shape shape=new java.awt.geom.RoundRectangle2D.Float(.5f,.5f,getWidth()-1f,getHeight()-1f,8,8);
            if(isSelected() || getModel().isRollover()) { g.setColor(isSelected() ? Theme.now().selection() : Theme.now().track()); g.fill(shape); }
            if(isFocusOwner()) { g.setColor(Theme.now().accent()); g.draw(shape); }
            g.dispose();
        }
    }
}
