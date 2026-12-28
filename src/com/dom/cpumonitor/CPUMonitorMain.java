package com.dom.cpumonitor;


import com.dom.cpumonitor.gui.CPUMiniFrame;
import com.dom.cpumonitor.gui.CPUMonitorFrame;
import com.dom.cpumonitor.gui.SplashWindow;
import com.dom.cpumonitor.jaxb.CPUMonitor;


import com.dom.cpumonitor.utilities.JSCHLogger;

import com.jcraft.jsch.JSch;

import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

import java.io.File;

import java.net.URL;

import java.util.HashMap;
import java.util.Map;

import java.util.logging.Handler;

import java.util.logging.Level;

import java.util.logging.LogManager;
import java.util.logging.Logger;

import javax.swing.JFrame;

import org.apache.commons.cli.BasicParser;
import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.CommandLineParser;
import org.apache.commons.cli.HelpFormatter;
import org.apache.commons.cli.Option;
import org.apache.commons.cli.OptionGroup;
import org.apache.commons.cli.Options;
import org.apache.commons.cli.ParseException;


public class CPUMonitorMain {

  public enum CommandLineOptions {

    CONFIGFILE,
    DISPLAY;

  }

  public enum Display {

    DETAILED,
    MINI,
    TABLE;

  }

  private static final String DEFAULTCONFIGFILE = "cpu.xml";
  private static final int OVCHARTHEIGHT = 30;
  private static final int MENUHEIGHT = 52;
  private static final Logger logger = Logger.getLogger(CPUMonitorMain.class.getName());

  public CPUMonitorMain(String[] args) throws Exception {

    logger.entering(CPUMonitorMain.class.getName(), "CPUMonitorMain");
    System.setProperty("java.util.logging.config.class", "com.dom.logging.SimpleLoggerConfig");
    LogManager.getLogManager().readConfiguration();
    setMyLookAndFeel();
    SplashWindow splashFrame = null;
    URL imageURL = CPUMonitorMain.class.getClassLoader().getResource("images/CPUMonitorSplash.jpg");
    if (imageURL != null) {
      splashFrame = new SplashWindow(new Frame(), Toolkit.getDefaultToolkit().createImage(imageURL));
      splashFrame.display();
    } else {
      logger.finest("Splash image not found");
    }
    Map parameters = parseCommandLine(args);
    CPUMonitor c = CPUMonitorConfigFactory.getCPUMonitorFactory(new File((String)parameters.get(CPUMonitorMain.CommandLineOptions.CONFIGFILE)));
    
    logger.finest("Parsed XML for CPUMonitor");
    logger.finest("Number of charts = " + c.getMonitoredNode().size());
    int numberOfCharts = c.getMonitoredNode().size();
    if (parameters.get(CommandLineOptions.DISPLAY) == Display.DETAILED) {
      CPUMonitorFrame cpmf = new CPUMonitorFrame(c, splashFrame);
      cpmf.addConnectionListener(splashFrame);
      cpmf.setSize(700, (numberOfCharts * 110) + 52);
      cpmf.setTitle(c.getTitle());
      cpmf.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
      cpmf.addWindowListener(new WindowAdapter() {

          public void windowClosing(WindowEvent e) {
            logger.info("Exiting");
            System.exit(0);
          }

        });
      centerAndShow(cpmf);
    } else if (parameters.get(CommandLineOptions.DISPLAY) == Display.MINI) {
      CPUMiniFrame cpmf = new CPUMiniFrame(c, splashFrame);
      cpmf.addConnectionListener(splashFrame);
      cpmf.setSize(600, ((numberOfCharts * 30) + 52));
      logger.finest("Window Size x = " + 600 + "  y = " + ((numberOfCharts * 30) + 20));
      cpmf.setTitle(c.getTitle());
      cpmf.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
      cpmf.addWindowListener(new WindowAdapter() {

          public void windowClosing(WindowEvent e) {
            logger.info("Exiting");
            System.exit(0);
          }

        });
      centerAndShow(cpmf);
    }
    splashFrame.dispose();
    logger.exiting(CPUMonitorMain.class.getName(), "CPUMonitorMain");
  }

  private void setMyLookAndFeel() {

    if (System.getProperties().getProperty("os.name").equals("Mac OS X")) {
      System.setProperty("com.apple.mrj.application.apple.menu.about.name", "CPUMonitor");
    }
  }


  public static void centerAndShow(Window aWindow) {
    //aWindow.pack();
    Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
    Dimension window = aWindow.getSize();
    if (window.height > screen.height) {
      window.height = screen.height;
    }
    if (window.width > screen.width) {
      window.width = screen.width;
    }
    int xCoord = (screen.width / 2 - window.width / 2);
    int yCoord = (screen.height / 2 - window.height / 2);
    aWindow.setLocation(xCoord, yCoord);
    aWindow.setVisible(true);
  }


  public static void main(String[] args) {
    try {
      com.dom.cpumonitor.CPUMonitorMain cPUMonitorChart = new com.dom.cpumonitor.CPUMonitorMain(args);
    } catch (Exception e) {
      logger.log(Level.SEVERE,"Unexpected Exception : ", e);
      System.exit(-1);
    } catch (Error er) {
      logger.log(Level.SEVERE,"Unexpected exception in main()", er);
    }
  }

  public static Map parseCommandLine(String[] args) throws Exception {
    Options options = getOptions();
    CommandLineParser clp = new BasicParser();
    Map commandLineParameters = new HashMap();
    commandLineParameters.put(CPUMonitorMain.CommandLineOptions.DISPLAY, Display.DETAILED); // set the default;
    CommandLine cl = null;
    try {
      cl = clp.parse(options, args);

      if (cl.hasOption("h")) {
        HelpFormatter formatter = new HelpFormatter();
        formatter.printHelp("parameters:", options);
        System.exit(0);
      } else {

        if (cl.hasOption("c")) {
          commandLineParameters.put(CPUMonitorMain.CommandLineOptions.CONFIGFILE, cl.getOptionValue("c"));
        } else {
          commandLineParameters.put(CPUMonitorMain.CommandLineOptions.CONFIGFILE, DEFAULTCONFIGFILE);
        }
        if (cl.hasOption("dd")) {
          commandLineParameters.put(CPUMonitorMain.CommandLineOptions.DISPLAY, Display.DETAILED);
        }
        if (cl.hasOption("md")) {
          commandLineParameters.put(CPUMonitorMain.CommandLineOptions.DISPLAY, Display.MINI);
        }
        //        if (cl.hasOption("td")) {
        //          commandLineParameters.put(CPUMonitorMain.CommandLineOptions.DISPLAY, Display.TABLE);
        //        }

        if (cl.hasOption("debug")) {
//          Syslog.setLogMask("DEBUG");
//          mainLogger.setLevel(Level.FINE);
          JSch.setLogger(new JSCHLogger());   
          System.setProperty("java.util.logging.config.class", "com.dom.util.logging.LoggerConfig");
          LogManager.getLogManager().readConfiguration();
        }
      }
      return commandLineParameters;
    } catch (ParseException e) {
      System.out.println("ERROR : " + e.getMessage());
      HelpFormatter formatter = new HelpFormatter();
      formatter.printHelp("parameters:", options);
      throw new RuntimeException(e.getMessage());
    }
  }

  public static Options getOptions() {
    Options options = new Options();
    OptionGroup optionsGroup1 = new OptionGroup();
    Option option4 = new Option("c", "specify config file");
    option4.setArgs(1);
    option4.setArgName("filename");
    Option option5 = new Option("dd", "detailed display");
    Option option6 = new Option("md", "mini display");

    Option option100 = new Option("h", "print this message");
    option100.setLongOpt("help");
    Option option20 = new Option("debug", "turn on debug information");
    optionsGroup1.addOption(option5);
    optionsGroup1.addOption(option6);
    options.addOptionGroup(optionsGroup1);
    options.addOption(option4);
    options.addOption(option20);
    options.addOption(option100);
    return options;
  }

}
