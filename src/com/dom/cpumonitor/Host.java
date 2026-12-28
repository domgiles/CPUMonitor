package com.dom.cpumonitor;

/**
 * One host to watch.
 * @param name what it's called on the display and in recordings
 * @param port 22 unless told otherwise
 * @param password scrambled, or an env(NAME) reference; the key's passphrase when there is a key; may be empty then
 * @param privateKey the path of an SSH private key, or null to log in with the password, or with the standard keys if that's empty too
 * @param comment a few words shown beside the name, or null
 */
record Host(String name,String address,int port,String username,String password,String privateKey,String comment) {
    static final int SSH=22;
    Host {
        if(password==null) password="";
        if(privateKey!=null && privateKey.isBlank()) privateKey=null;
        if(comment!=null && comment.isBlank()) comment=null;
    }
    /** Whether it logs in with an SSH key, its own or the standard ones, and not a password. */
    boolean byKey() { return privateKey!=null || password.isEmpty(); }
    /** As it would be typed after ssh, with the port only when it's an unusual one. */
    String login() { return username+"@"+address+(port==SSH ? "" : ":"+port); }
    Host withPassword(String password) { return new Host(name,address,port,username,password,privateKey,comment); }
    /** Never the password, scrambled or not. */
    @Override public String toString() { return name+" ("+login()+")"; }
}
