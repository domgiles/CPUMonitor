package com.dom.cpumonitor;

import com.jcraft.jsch.*;
import java.net.*;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.xml.sax.SAXException;

/** Normal messages say what to do and leave out raw library diagnostics; debug keeps the cause. */
public final class ErrorReporter {
    private static volatile boolean debug;
    private ErrorReporter() { }
    static void setDebug(boolean enabled) { debug=enabled; }
    static void report(Logger logger,Level level,String context,Throwable failure) {
        if(debug) logger.log(level.intValue()<Level.INFO.intValue() ? Level.INFO : level,context+": "+describe(failure),failure);
        else logger.log(level,context+": "+describe(failure));
    }
    static void startup(Throwable failure) {
        System.err.println(describe(failure));
        if(debug) failure.printStackTrace(System.err);
        else if(!describe(failure).contains("Use -debug")) System.err.println("Use -debug for diagnostic details.");
    }
    /** Whether the host turned the login down, as opposed to not being reached. */
    static boolean isLogin(Throwable failure) {
        for(Throwable cause=failure;cause!=null;cause=cause.getCause()) {
            String message=cause.getMessage();
            if(cause instanceof JSchException && message!=null && (message.startsWith("Auth ") || message.startsWith("Too many authentication failures"))) return true;
        }
        return false;
    }
    /** Whether an SSH key couldn't be opened, which trying again won't change. */
    static boolean isPassphrase(Throwable failure) {
        String message=failure instanceof JSchException ? String.valueOf(failure.getMessage()) : "";
        return message.startsWith("Incorrect passphrase") || message.startsWith("USERAUTH fail");
    }
    static String describe(Throwable failure) {
        if(isPassphrase(failure)) return "The SSH key needs a passphrase, and the one given (if any) doesn\u2019t open it.";
        if(isLogin(failure)) return "The host refused the login. Check the username and the password or SSH key.";
        Throwable current=failure;
        for(int depth=0;depth<16 && current!=null;depth++,current=current.getCause()) {
            if(current instanceof ConfigurationException || current instanceof CollectionException) return current.getMessage();
            if(current instanceof java.security.GeneralSecurityException && !(failure instanceof JSchException)) return "The saved password can\u2019t be read. Type it again with Edit\u2026";
            if(current instanceof JSchChangedHostKeyException)
                return "The host\u2019s identity key isn\u2019t the one seen before. If the host was rebuilt, use Edit\u2026 and \u201cTrust its new key\u201d. If not, find out why first.";
            if(current instanceof JSchHostKeyException) return "The host\u2019s identity key couldn\u2019t be accepted.";
            if(current instanceof JSchAlgoNegoFailException) return "The host\u2019s SSH server is too old: it has no encryption method in common with this monitor.";
            if(current instanceof UnknownHostException) return "There\u2019s no host with that name. Check the spelling, or use its IP address.";
            if(current instanceof ConnectException) return "Nothing answered on that port. Check that the host is up and accepts SSH connections.";
            if(current instanceof NoRouteToHostException || current instanceof SocketTimeoutException) return "The host didn\u2019t answer in time. Check the network and any firewall.";
            if(current instanceof SAXException) return "The configuration file isn\u2019t valid. Check the XML and that every host has a HostName and a Username.";
        }
        if(failure instanceof JSchException) {
            String message=String.valueOf(failure.getMessage());
            if(message.contains("timeout") || message.contains("timed out")) return "The host didn\u2019t answer in time. Check the network and any firewall.";
            if(message.contains("privatekey") || message.contains("PrivateKey")) return "The SSH key can\u2019t be read. Choose the private key file, not the .pub one.";
            return "The SSH connection failed. Check that the host is up and accepts SSH connections.";
        }
        if(failure instanceof IllegalArgumentException && failure.getCause() instanceof org.apache.commons.cli.ParseException)
            return "Invalid command-line arguments. Use -h to see the available options.";
        if(failure instanceof IllegalArgumentException && failure.getMessage()!=null) return failure.getMessage();
        if(failure instanceof java.io.IOException) return "File access failed. Check the file location and read/write permissions.";
        return "The operation could not complete. Use -debug for diagnostic details.";
    }
}
