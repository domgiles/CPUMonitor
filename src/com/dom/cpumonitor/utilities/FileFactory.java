package com.dom.cpumonitor.utilities;


import java.io.File;

import java.text.DecimalFormat;

import java.util.logging.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class FileFactory {
  
  private static final Logger logger = Logger.getLogger(FileFactory.class.getName());

  public FileFactory() {
  }

  public static File laterVerisonOfFile(File file) {
    
    File dir = file.getParentFile();
    String fileName = file.getName();
    String fileNameNoExt = null;
    String extension = null;

    if (file.isFile()) {
      Pattern pDot = Pattern.compile("\\.");
      Matcher m = pDot.matcher(fileName);

      if (m.find()) {
        extension = fileName.substring(m.start(), fileName.length());
        fileNameNoExt = fileName.substring(0, m.start());
      }

      Pattern pNum = Pattern.compile("[0-9]");
      Pattern pExt = Pattern.compile(extension);
      logger.finest("Entering laterVerisonOfFile() extension = " + extension);
      Pattern pFile = Pattern.compile(fileNameNoExt);
      ExtensionFilter ef = new ExtensionFilter(extension);
      logger.finest("Just before dir.list()");

      //String[]        fileNames = dir.list(ef);
      String[] fileNames = dir.list();

      int num = 0;

      logger.finest("Got a list of files to examine");

      for (int i = 0; i < fileNames.length; i++) {
        String newfileName = fileNames[i];
        m = pNum.matcher(newfileName);

        if (m.find()) {
          int numStart = m.start();
          int extStart = 0;
          m = pExt.matcher(newfileName);

          if (m.find()) {
            extStart = m.start();
          }

          int newNum = 0;

          try {
            newNum = Integer.parseInt(newfileName.substring(numStart, extStart));
          } catch (Exception e) {
          }

          num = (num > newNum) ? num : newNum;
        }
      }

      DecimalFormat form = new DecimalFormat("00000");
      fileName = fileNameNoExt + form.format((double)++num) + extension;
      logger.finest("New file name is " + fileName);
    }

    return new File(dir, fileName);
  }

}
