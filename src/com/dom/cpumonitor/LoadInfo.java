package com.dom.cpumonitor;

import java.io.Serializable;

import java.util.EventObject;


public class LoadInfo extends EventObject implements Serializable, Cloneable {

  private int usr = 0;
  private int sys = 0;
  private int wait = 0;
  private int idle = 0;
  private int bi = 0;
  private int bo = 0;
  private long time = 0L;

  public LoadInfo(Object source) {
    super(source);
  }
  
  public LoadInfo(Object source, long time, int usr, int sys, int wait, int idle) {
    super(source);
    this.time = time;
    this.usr = usr;
    this.sys = sys;
    this.wait = wait;
    this.idle = idle;
  }

  public LoadInfo(Object source, int usr, int sys, int wait, int idle, int bi, int bo) {
    super(source);
    this.time = System.currentTimeMillis();
    this.usr = usr;
    this.sys = sys;
    this.wait = wait;
    this.idle = idle;
    this.bi = bi;
    this.bo = bo;
  }
  
  public LoadInfo(Object source, long time, int usr, int sys, int wait, int idle, int bi, int bo) {
    super(source);
    this.time = time;
    this.usr = usr;
    this.sys = sys;
    this.wait = wait;
    this.idle = idle;
    this.bi = bi;
    this.bo = bo;
  }

  public void setUsr(int usr) {
    this.usr = usr;
  }

  public int getUsr() {
    return usr;
  }

  public void setSys(int sys) {
    this.sys = sys;
  }

  public int getSys() {
    return sys;
  }

  public void setWait(int wait) {
    this.wait = wait;
  }

  public int getWait() {
    return wait;
  }

  public void setIdle(int idle) {
    this.idle = idle;
  }

  public int getIdle() {
    return idle;
  }

  public void setBi(int bi) {
    this.bi = bi;
  }

  public int getBi() {
    return bi;
  }

  public void setBo(int bo) {
    this.bo = bo;
  }

  public int getBo() {
    return bo;
  }
  
  public Object clone() {
    
    LoadInfo newCPU = new LoadInfo(this.getSource(),
    this.getTime(),
    this.getUsr(),
    this.getSys(),
    this.getWait(),
    this.getIdle(),
    this.getBi(),
    this.getBo());
    return newCPU;
  }

  public long getTime() {
    return time;
  }

}
