package com.dom.cpumonitor;


import com.dom.cpumonitor.osmonitor.LinuxMonitoredServer;
import com.dom.cpumonitor.osmonitor.MacOSMonitoredServer;
import com.dom.cpumonitor.osmonitor.MonitoredServer;
import com.dom.cpumonitor.osmonitor.MonitoredServer.OperatingSystem;
import com.dom.cpumonitor.osmonitor.SolarisMonitoredServer;

import com.jcraft.jsch.Channel;
import com.jcraft.jsch.ChannelExec;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import java.util.logging.*;


public class MonitoredServerFactory {
  
  private static final Logger logger = Logger.getLogger(MonitoredServerFactory.class.getName());

  public static MonitoredServer getMonitoredServer(String username, String password, String hostname, Integer port) throws Exception {

    logger.finest("getMonitoredServer()");
    
    MonitoredServer monitoredServer = null;
    JSch jsch = new JSch();
    Session session = jsch.getSession(username, hostname, checkForNull(port, new Integer(22)));
    PasswordInfo pwi = new PasswordInfo();
    String s1 = password.substring(password.indexOf("(")+1,password.length() -1);
    pwi.setPassword(CPUMonitorConfigFactory.decrypt(s1));
    session.setUserInfo(pwi);
    session.connect();
    String command = "uname";
    Channel channel = session.openChannel("exec");
    ((ChannelExec)channel).setCommand(command);
    channel.setInputStream(null);
    ((ChannelExec)channel).setErrStream(System.err);
    BufferedReader in = new BufferedReader(new InputStreamReader(channel.getInputStream()));
    channel.connect();
    String sos = in.readLine();
    OperatingSystem os = MonitoredServer.OperatingSystem.getValue(sos);
    channel.disconnect();
    logger.finest("Got OS => " + sos);
    switch (os) {
    case MacOS:
      {
        monitoredServer = new MacOSMonitoredServer(session);
        monitoredServer.setHostname(hostname);
      }
      break;

    case Linux:
      {
        monitoredServer = new LinuxMonitoredServer(session);
        monitoredServer.setHostname(hostname);
      }
      break;
    case Solaris:
      {
        monitoredServer = new SolarisMonitoredServer(session);
        monitoredServer.setHostname(hostname);
      }
      break;
    }
    logger.finest("Got Details");
    return monitoredServer;
  }
  
  public static MonitoredServer getMonitoredServerClear(String username, String password, String hostname, Integer port) throws Exception {

    logger.finest("getMonitoredServer()");
    MonitoredServer monitoredServer = null;
    JSch jsch = new JSch();
    Session session = jsch.getSession(username, hostname, checkForNull(port, new Integer(22)));
    PasswordInfo pwi = new PasswordInfo();
    pwi.setPassword(password);
    session.setUserInfo(pwi);
    session.connect();
    String command = "uname";
    Channel channel = session.openChannel("exec");
    ((ChannelExec)channel).setCommand(command);
    channel.setInputStream(null);
    ((ChannelExec)channel).setErrStream(System.err);
    BufferedReader in = new BufferedReader(new InputStreamReader(channel.getInputStream()));
    channel.connect();
    String sos = in.readLine();
    OperatingSystem os = MonitoredServer.OperatingSystem.getValue(sos);
    channel.disconnect();
    logger.finest("Got OS => " + sos);
    switch (os) {
    case MacOS:
      {
        monitoredServer = new MacOSMonitoredServer(session);
        monitoredServer.setHostname(hostname);
      }
      break;

    case Linux:
      {
        monitoredServer = new LinuxMonitoredServer(session);
        monitoredServer.setHostname(hostname);
      }
      break;
    case Solaris:
      {
        monitoredServer = new SolarisMonitoredServer(session);
        monitoredServer.setHostname(hostname);
      }
      break;
    }
    logger.finest("Got Details");
    return monitoredServer;
  }
  
    public static <T> T checkForNull(T value, T mydefault) {
        return (value == null) ? mydefault : value;
    }

}
