package com.dom.cpumonitor;

import com.jcraft.jsch.UserInfo;


public class PasswordInfo implements UserInfo {

  String password = null;

  public String getPassphrase() {
    return null;
  }

  public String getPassword() {
    return password;
  }

  public void setPassword(String password) {
    this.password = password;
  }

  public boolean promptPassword(String string) {
    return true;
  }

  public boolean promptPassphrase(String string) {
    return true;
  }

  public boolean promptYesNo(String str) {
    return true;
  }

  public void showMessage(String string) {
  }

}
