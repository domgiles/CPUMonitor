package com.dom.cpumonitor;

import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Draws the guide's pictures at twice their size, from made-up hosts and without opening a window. Run with "ant screenshots". */
public final class GuideScreenshots {
    private static File folder;
    private static final Path FILE=Path.of("cpu.xml");
    public static void main(String[] args) throws Exception {
        folder=new File(args[0]); folder.mkdirs(); Path state=Files.createTempDirectory("cpumonitor-screenshots");
        SwingUtilities.invokeAndWait(()->{
            try { draw(new AppSettings(state.resolve("preferences.properties"))); } catch(Exception e) { throw new IllegalStateException(e); }
        });
        System.exit(0);
    }
    private static CPUMonitorFrame frame(List<Host> hosts,AppSettings settings) {
        CPUMonitorFrame frame=new CPUMonitorFrame(new HostsFile.Contents(HostsFile.TITLE,hosts),new HostsFile(FILE),settings,false,new Demo.Feeds()); frame.addNotify(); frame.refresh(); return frame;
    }
    private static void draw(AppSettings settings) throws Exception {
        List<Host> four=List.of(Demo.HOSTS.get(0),Demo.HOSTS.get(1),Demo.HOSTS.get(2),Demo.HOSTS.get(4));
        Theme.apply(Theme.Appearance.WHITE,false);
        CPUMonitorFrame all=frame(four,settings); shoot(all,"all-hosts",1240,800);
        HostMonitor first=all.monitors().get(0); all.select(first); shoot(all,"one-host",1240,800);
        HistoryChart chart=all.page(first).chart(HistoryChart.Kind.CPU); point(chart,.62); shoot(all,"one-host",1240,800); point(chart,-1);
        all.select(null); all.setSmall(true); shoot(all,"small-window",760,470); shoot(all,"small-window-narrow",430,470); all.setSmall(false);
        shoot(frame(List.of(Demo.HOSTS.get(5),Demo.HOSTS.get(0)),settings),"host-stopped",1240,560);
        shoot(frame(List.of(),settings),"first-run",1240,560);
        HostDialog add=new HostDialog(all,null,false,FILE,name->false,host->{ },host->{ });
        add.address.setText("rac3.example.com"); add.name.setText("RAC node 3"); add.user.setText("oracle"); add.password.setText("not-a-password"); add.comment.setText("Production cluster"); add.note.say("Connected. Oracle Linux Server 9.4 \u00b7 32 cores \u00b7 256 GB",false);
        add.addNotify(); paint(add.getContentPane(),"add-host");
        HostDialog key=new HostDialog(all,Demo.HOSTS.get(2),false,FILE,name->false,host->{ },host->{ }); key.addNotify(); paint(key.getContentPane(),"ssh-key");
        PreferencesFrame choices=new PreferencesFrame(all,new Preference(),Theme.Appearance.WHITE,look->{ }); choices.addNotify(); paint(choices.getContentPane(),"preferences");
        Theme.apply(Theme.Appearance.BLACK,false);
        CPUMonitorFrame black=frame(four,settings); shoot(black,"all-hosts-black",1240,800); black.select(black.monitors().get(1)); shoot(black,"one-host-black",1240,800);
        black.select(null); black.setSmall(true); shoot(black,"small-window-black",760,470);
    }
    private static void point(HistoryChart chart,double share) {
        int x=(int)(chart.getWidth()*share); chart.dispatchEvent(new MouseEvent(chart,share<0 ? MouseEvent.MOUSE_EXITED : MouseEvent.MOUSE_MOVED,0,0,x,40,0,false));
    }
    private static void shoot(CPUMonitorFrame frame,String name,int width,int height) throws Exception {
        Insets in=frame.getInsets(); frame.setSize(width+in.left+in.right,height+in.top+in.bottom); frame.fit(width);
        for(int i=0;i<4;i++) { invalidate(frame); frame.validate(); } // Wrapped text and keys settle once their width is known.
        frame.fit(width); frame.validate(); paint(frame.getContentPane(),name);
    }
    private static void invalidate(Container container) { container.invalidate(); for(Component child:container.getComponents()) if(child instanceof Container inner) invalidate(inner); }
    private static void paint(Container view,String name) throws Exception {
        view.validate(); BufferedImage image=new BufferedImage(view.getWidth()*2,view.getHeight()*2,BufferedImage.TYPE_INT_RGB); Graphics2D g=image.createGraphics(); g.scale(2,2); view.printAll(g); g.dispose();
        ImageIO.write(image,"png",new File(folder,name+".png")); System.out.println(name+" "+image.getWidth()+"x"+image.getHeight());
    }
}
