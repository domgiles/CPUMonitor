package com.dom.cpumonitor;

import com.jcraft.jsch.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.function.BooleanSupplier;

/** A logged-in SSH session that can run collect.sh. Host keys are remembered the first time and must match from then on. */
final class SshHost implements AutoCloseable {
    interface Lines { /** False to stop reading. */ boolean line(String line) throws IOException; }
    private static final int CONNECT_MILLIS=15_000,ALIVE_MILLIS=10_000;
    private static final long SILENCE_MILLIS=30_000;
    private static final Object KEYS=new Object();
    private final Session session;

    private SshHost(Session session) { this.session=session; }

    static Path knownHosts() { return state().resolve("known_hosts"); }
    static Path state() { return Path.of(System.getProperty("cpumonitor.state.dir",Path.of(System.getProperty("user.home"),".cpumonitor").toString())); }

    static SshHost connect(Host host) throws Exception {
        String secret=Passwords.reveal(host.password());
        JSch ssh=new JSch(); Path known=knownHosts();
        synchronized(KEYS) {
            Files.createDirectories(known.toAbsolutePath().getParent()); if(!Files.exists(known)) Files.createFile(known);
            ssh.setKnownHosts(known.toString());
        }
        int keys=1;
        if(host.byKey() && host.privateKey()==null) keys=addStandardKeys(ssh);
        else if(host.byKey()) {
            if(!Files.isReadable(Path.of(host.privateKey()))) throw new ConfigurationException("The SSH key file can\u2019t be read: "+host.privateKey());
            ssh.addIdentity(host.privateKey(),secret.isEmpty() ? null : secret.getBytes(StandardCharsets.UTF_8));
        }
        Session session=ssh.getSession(host.username(),host.address(),host.port());
        session.setConfig("StrictHostKeyChecking","yes");
        session.setConfig("PreferredAuthentications",host.byKey() ? "publickey" : "password,keyboard-interactive");
        session.setConfig("MaxAuthTries",String.valueOf(keys));
        if(!host.byKey()) { session.setPassword(secret.getBytes(StandardCharsets.UTF_8)); session.setUserInfo(new Answers(secret)); }
        session.setHostKeyRepository(new FirstSeen(ssh.getHostKeyRepository()));
        session.setServerAliveInterval(ALIVE_MILLIS); session.setServerAliveCountMax(2);
        session.setDaemonThread(true);
        try { session.connect(CONNECT_MILLIS); return new SshHost(session); }
        catch(Exception | Error e) { session.disconnect(); throw e; }
    }

    /** The keys ssh itself would try, for a host with none of its own. One with a passphrase is passed over, as there's nobody to ask for it. */
    private static int addStandardKeys(JSch ssh) throws Exception {
        Path folder=Path.of(System.getProperty("user.home"),".ssh"); int added=0; boolean locked=false;
        for(String name:new String[]{"id_ed25519","id_ecdsa","id_rsa"}) {
            String file=folder.resolve(name).toString(); if(!Files.isReadable(Path.of(file))) continue;
            try {
                KeyPair key=KeyPair.load(ssh,file); boolean encrypted=key.isEncrypted(); key.dispose();
                if(encrypted) locked=true; else { ssh.addIdentity(file); added++; }
            } catch(JSchException e) { java.util.logging.Logger.getLogger(SshHost.class.getName()).fine(()->"Passed over "+file+": "+e.getMessage()); }
        }
        if(added==0) throw new ConfigurationException(locked ? "Your standard SSH key has a passphrase. Use Edit\u2026 to choose the key file and enter it."
            : "There\u2019s no standard SSH key in ~/.ssh. Use Edit\u2026 to choose a key file or log in with a password.");
        return added;
    }

    /** Runs the script and hands over each line until told to stop, interrupted, or the host goes quiet. */
    void collect(int seconds,BooleanSupplier carryOn,Lines lines) throws Exception {
        ChannelExec channel=(ChannelExec)session.openChannel("exec");
        try {
            channel.setCommand("sh"); // The script goes in on standard input, so the login shell never has to understand it.
            channel.setInputStream(new ByteArrayInputStream(script(seconds).getBytes(StandardCharsets.UTF_8)));
            ByteArrayOutputStream complaints=new ByteArrayOutputStream(); channel.setErrStream(complaints);
            InputStream in=channel.getInputStream(); channel.connect(CONNECT_MILLIS);
            ByteArrayOutputStream line=new ByteArrayOutputStream(); byte[] block=new byte[8192];
            long heard=System.nanoTime(),patience=(SILENCE_MILLIS+seconds*1000L)*1_000_000;
            while(carryOn.getAsBoolean()) {
                int ready=in.available();
                if(ready>0) {
                    int got=in.read(block,0,Math.min(ready,block.length)); heard=System.nanoTime();
                    for(int i=0;i<got;i++) {
                        if(block[i]!='\n') { if(line.size()<1<<20) line.write(block[i]); continue; }
                        String text=line.toString(StandardCharsets.UTF_8); line.reset();
                        if(!lines.line(text.endsWith("\r") ? text.substring(0,text.length()-1) : text)) return;
                    }
                } else if(channel.isClosed() || !session.isConnected()) {
                    if(in.available()>0) continue;
                    java.util.logging.Logger.getLogger(SshHost.class.getName()).fine(()->"Collection ended: "+complaints.toString(StandardCharsets.UTF_8));
                    throw new CollectionException("The host closed the connection.",false);
                } else if(System.nanoTime()-heard>patience) throw new CollectionException("The host has stopped sending figures.",false);
                else Thread.sleep(40);
            }
        } finally { channel.disconnect(); }
    }
    static String script(int seconds) throws IOException {
        try(InputStream in=SshHost.class.getClassLoader().getResourceAsStream("scripts/collect.sh")) {
            if(in==null) throw new IOException("scripts/collect.sh is missing");
            return new String(in.readAllBytes(),StandardCharsets.UTF_8).replace("n=INTERVAL","n="+seconds);
        }
    }
    @Override public void close() { session.disconnect(); }

    /** Forgets a host's key, for one that has been rebuilt. */
    static void forget(Host host) throws Exception {
        synchronized(KEYS) {
            if(!Files.exists(knownHosts())) return;
            JSch ssh=new JSch(); ssh.setKnownHosts(knownHosts().toString());
            ssh.getHostKeyRepository().remove(host.port()==Host.SSH ? host.address() : "["+host.address()+"]:"+host.port(),null);
        }
    }

    /** Accepts and remembers the key of a host that hasn't been seen before. One that has changed is still refused. */
    private record FirstSeen(HostKeyRepository keys) implements HostKeyRepository {
        @Override public int check(String host,byte[] key) {
            synchronized(KEYS) {
                int seen=keys.check(host,key);
                if(seen!=NOT_INCLUDED) return seen;
                HostKey[] others=keys.getHostKey(host,null);
                if(others!=null && others.length>0) return CHANGED; // Known, but by a key of another type.
                try { keys.add(new HostKey(host,key),null); return OK; }
                catch(JSchException e) { return NOT_INCLUDED; }
            }
        }
        @Override public void add(HostKey key,UserInfo user) { keys.add(key,user); }
        @Override public void remove(String host,String type) { keys.remove(host,type); }
        @Override public void remove(String host,String type,byte[] key) { keys.remove(host,type,key); }
        @Override public String getKnownHostsRepositoryID() { return keys.getKnownHostsRepositoryID(); }
        @Override public HostKey[] getHostKey() { return keys.getHostKey(); }
        @Override public HostKey[] getHostKey(String host,String type) { return keys.getHostKey(host,type); }
    }
    /** Many servers ask for the password as a question. Only a single hidden prompt is answered with it. */
    private record Answers(String password) implements UserInfo,UIKeyboardInteractive {
        @Override public String[] promptKeyboardInteractive(String destination,String name,String instruction,String[] prompt,boolean[] echo) {
            return prompt.length==0 ? new String[0] : prompt.length==1 && !echo[0] ? new String[]{password} : null;
        }
        @Override public String getPassphrase() { return null; }
        @Override public String getPassword() { return password; }
        @Override public boolean promptPassword(String message) { return true; }
        @Override public boolean promptPassphrase(String message) { return false; }
        @Override public boolean promptYesNo(String message) { return false; }
        @Override public void showMessage(String message) { }
        @Override public String toString() { return "Answers"; }
    }
}
