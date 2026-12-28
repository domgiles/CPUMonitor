package com.dom.cpumonitor.utilities;

import java.util.logging.*;



public class JSCHLogger implements com.jcraft.jsch.Logger {
    
    private static final Logger logger = Logger.getLogger(JSCHLogger.class.getName());

    static java.util.Hashtable<Integer, String> name = new java.util.Hashtable<Integer, String>();

    static {
        name.put(new Integer(DEBUG), "DEBUG: ");
        name.put(new Integer(INFO), "INFO: ");
        name.put(new Integer(WARN), "WARN: ");
        name.put(new Integer(ERROR), "ERROR: ");
        name.put(new Integer(FATAL), "FATAL: ");
    }

    public boolean isEnabled(int level) {
        return true;
    }

    public void log(int level, String message) {
        if (level == DEBUG) {
            logger.fine(message);
        } else if (level == INFO) {
            logger.info(message);
        } else if (level == WARN) {
            logger.log(Level.WARNING, message);
        } else if (level == ERROR) {
            logger.log(Level.WARNING, message);
        } else if (level == FATAL) {
            logger.log(Level.SEVERE, message);
        }
    }
}
