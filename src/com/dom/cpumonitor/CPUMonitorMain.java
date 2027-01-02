package com.dom.cpumonitor;

import java.nio.file.*;
import java.util.List;
import javax.swing.JFrame;
import org.apache.commons.cli.*;
import org.apache.commons.cli.help.HelpFormatter;

/** The command line, and starting the window. */
public final class CPUMonitorMain {
    private static final String DEFAULT_FILE="cpu.xml";
    /** @param chosen the file was named with -c, so it has to exist */
    record Choices(Path file,boolean chosen,CPUMonitorFrame.Corner corner) { }
    private CPUMonitorMain() { }

    public static void main(String[] args) {
        try {
            Choices choices=choices(args);
            if(choices==null) { help(); return; }
            start(choices);
        } catch(Exception e) { ErrorReporter.startup(e); System.exit(-1); }
    }
    /** What was asked for, or null for help. */
    static Choices choices(String[] args) throws Exception {
        CommandLine line;
        try { line=new DefaultParser().parse(options(),args); }
        catch(ParseException e) { System.out.println("ERROR : "+e.getMessage()); help(); throw new IllegalArgumentException("Invalid command-line arguments",e); }
        ErrorReporter.setDebug(line.hasOption("debug"));
        if(line.hasOption("h")) return null;
        boolean small=line.hasOption("small") || line.hasOption("md");
        return new Choices(Path.of(line.getOptionValue("c",DEFAULT_FILE)),line.hasOption("c"),small ? CPUMonitorFrame.Corner.named(line.getOptionValue("small","bottom-right")) : null);
    }
    private static void start(Choices choices) throws Exception {
        HostsFile store=new HostsFile(choices.file());
        // A first run needs no configuration file: hosts can be added from the window.
        HostsFile.Contents configuration=!choices.chosen() && !Files.exists(choices.file()) ? new HostsFile.Contents(HostsFile.TITLE,List.of()) : store.read();
        AppSettings settings=new AppSettings(SshHost.state().resolve("preferences.properties"));
        boolean systemDark=settings.appearance()==Theme.Appearance.SYSTEM && Theme.systemIsDark();
        System.setProperty("apple.awt.application.name","CPU Monitor"); AppIcon.putInDock();
        SwingStartup.run(()->{
            Theme.apply(settings.appearance(),systemDark);
            CPUMonitorFrame frame=new CPUMonitorFrame(configuration,store,settings,systemDark);
            try {
                Runtime.getRuntime().addShutdownHook(new Thread(frame::shutdownMonitoring,"cpumonitor-shutdown-hook"));
                frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                if(choices.corner()!=null) { frame.setCorner(choices.corner()); frame.setSmall(true); }
                frame.startMonitoring(); frame.open(); frame.exitApplicationOnClose();
            } catch(RuntimeException e) { frame.dispose(); throw e; }
        });
    }
    private static void help() throws java.io.IOException {
        HelpFormatter formatter=HelpFormatter.builder().setShowSince(false).get();
        formatter.setSyntaxPrefix("usage:"); formatter.printHelp("cpumonitor",null,options(),null,false);
    }
    private static Options options() {
        Options options=new Options();
        options.addOption(Option.builder("c").hasArg().argName("filename").desc("use this configuration file instead of cpu.xml").get());
        options.addOption(Option.builder().longOpt("small").optionalArg(true).numberOfArgs(1).argName("corner")
            .desc("start as a small window in a corner of the screen: top-left, top-right, bottom-left or bottom-right (the default)").get());
        options.addOption(new Option("md","the same as --small, as in earlier versions"));
        options.addOption(new Option("dd","start as the full window (the default), as in earlier versions"));
        options.addOption(new Option("debug","include diagnostic details and exception stack traces"));
        options.addOption(Option.builder("h").longOpt("help").desc("print this message").get());
        return options;
    }
}
