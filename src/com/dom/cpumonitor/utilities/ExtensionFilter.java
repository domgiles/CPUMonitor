package com.dom.cpumonitor.utilities;

import java.io.File;
import java.io.FilenameFilter;

import java.util.logging.*;

import javax.swing.filechooser.FileFilter;


public class ExtensionFilter extends FileFilter implements FilenameFilter {

  private String extension;
  private static final Logger logger = Logger.getLogger(ExtensionFilter.class.getName());

  public ExtensionFilter(String ext) {
    if (ext != null) {
      if (ext.charAt(0) != '.') {
        extension = "." + ext;
      } else {
        extension = ext;
      }
    } else {
      extension = "";
    }
  }

  public boolean accept(File dir, String name) {
    logger.finest("accept(File dir, String name) called for file " + name);
    boolean result = false;
    File file = new File(dir, name);

    if (name.endsWith(extension) || file.isDirectory()) {
      result = true;
    }

    return result;
  }

  public boolean accept(File file) {
    logger.finest("accept(File file) called for file " + file);
    boolean result = false;

    if (file.getName().endsWith(extension) || file.isDirectory()) {
      result = true;
    }

    return result;
  }

  public String getDescription() {
    return extension + " files";
  }

}
