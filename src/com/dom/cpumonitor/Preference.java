package com.dom.cpumonitor;

import java.util.ArrayList;
import java.util.List;


public class Preference {

  private int refreshRate = 2;
  private boolean dynamicallyReset = false;
  private List<PreferenceListener> preferenceListeners = new ArrayList<PreferenceListener>();
  

  public Preference() {
  }
  
  public Preference(int refreshRate, boolean dynamicallyReset) {
    this.refreshRate = refreshRate;
    this.dynamicallyReset = dynamicallyReset;
  }

  public void setRefreshRate(int refreshRate) {
    this.refreshRate = refreshRate;
    firePreferenceChanged();
  }

  public int getRefreshRate() {
    return refreshRate * 1000;
  }

  public void setDynamicallyReset(boolean resizeIOChart) {
    this.dynamicallyReset = resizeIOChart;
    firePreferenceChanged();
  }

  public boolean isDynamicallyReset() {
    return dynamicallyReset;
  }

  public void addPreferenceListener(PreferenceListener pl) {
    preferenceListeners.add(pl);
  }

  private void firePreferenceChanged() {
    for (PreferenceListener pl: preferenceListeners) {
      pl.preferenceChanged();
    }
  }

}
