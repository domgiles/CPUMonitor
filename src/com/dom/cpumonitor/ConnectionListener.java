package com.dom.cpumonitor;

public interface ConnectionListener {

  public void connectingToEventOccured(String hostname);

  public void connectionEventOccured(int percentageConnected);

}
