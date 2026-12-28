package com.dom.cpumonitor;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class HostsFileTest {
    @TempDir Path directory;
    private Path file;
    private HostsFile store;
    @BeforeEach void open() { file=directory.resolve("cpu.xml"); store=new HostsFile(file); }
    private static Host host(String name,String address) { return new Host(name,address,22,"oracle","env(PW)",null,null); }
    private void write(String nodes) throws Exception { Files.writeString(file,"<CPUMonitor Title=\"Compute Nodes\" xmlns=\"http://www.dominicgiles.com/cpumonitor\">"+nodes+"</CPUMonitor>"); }
    private static String node(String host,String password) { return "<MonitoredNode><HostName>"+host+"</HostName><Username>oracle</Username><Password>"+password+"</Password><Comment>Node</Comment></MonitoredNode>"; }

    @Test void readsAnOlderFileAndScramblesItsPasswords() throws Exception {
        write(node("a","enc(xrPd0zdSQqw=)")+node("b","plain")+node("c","env(PW)"));
        HostsFile.Contents contents=store.read();
        assertEquals("Compute Nodes",contents.title()); assertEquals(List.of("a","b","c"),contents.hosts().stream().map(Host::name).toList());
        assertEquals("plain",Passwords.reveal(contents.hosts().get(1).password()));
        String saved=Files.readString(file); assertFalse(saved.contains("plain")); assertFalse(saved.contains("enc(")); assertTrue(saved.contains("env(PW)")); assertEquals(2,saved.split("enc2\\(",-1).length-1);
    }
    @Test void addsToAFileThatIsntThereYet() throws Exception {
        store.add(new Host("Node 1","rac1",2222,"opc","","/k/id","Cluster")); store.add(host("rac2","rac2"));
        assertEquals(List.of(new Host("Node 1","rac1",2222,"opc","","/k/id","Cluster"),host("rac2","rac2")),store.read().hosts());
        assertFalse(Files.readString(file).contains("<DisplayName>rac2"),"No need to say it twice");
    }
    @Test void changesKeepCommentsAndHostsAddedByHand() throws Exception {
        write("\n    <!-- mine -->\n    "+node("a","env(PW)")+"\n"); Host a=store.read().hosts().get(0);
        Files.writeString(file,Files.readString(file).replace("</CPUMonitor>",node("byhand","env(PW)")+"</CPUMonitor>"));
        store.replace(a,new Host("Renamed","a",22,"root","env(PW)",null,null));
        assertTrue(Files.readString(file).contains("<!-- mine -->")); assertEquals(List.of("Renamed","byhand"),store.read().hosts().stream().map(Host::name).toList());
        assertNull(store.read().hosts().get(0).comment());
        store.remove(store.read().hosts().get(0)); store.remove(store.read().hosts().get(0)); assertEquals(List.of(),store.read().hosts());
    }
    @Test void namesAreKeptApart() throws Exception {
        store.add(host("One","a")); assertThrows(ConfigurationException.class,()->store.add(host("One","b")));
        write(node("a","env(PW)")+node("a","env(PW)")); assertEquals(2,store.read().hosts().stream().map(Host::name).distinct().count());
    }
    @Test void anUnreadablePasswordDoesntStopTheOthers() throws Exception { write(node("a","enc(!!)")+node("b","env(PW)")); assertEquals(2,store.read().hosts().size()); }
    @Test void refusesWhatCantWork() throws Exception {
        write("<MonitoredNode><HostName>a</HostName></MonitoredNode>"); assertThrows(org.xml.sax.SAXException.class,store::read);
        Files.writeString(file,"<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]><CPUMonitor xmlns=\"http://www.dominicgiles.com/cpumonitor\"/>"); assertThrows(org.xml.sax.SAXException.class,store::read);
        assertThrows(ConfigurationException.class,()->HostsFile.check(new Host("a","a",0,"u","p",null,null)));
    }
    @Test void aHostWithNeitherPasswordNorKeyUsesTheStandardKeys() throws Exception {
        Host plain=new Host("a","a",22,"pi","",null,null); store.add(plain); assertFalse(Files.readString(file).contains("Password")); assertEquals(plain,store.read().hosts().get(0)); assertTrue(plain.byKey());
        assertFalse(host("b","b").byKey()); assertTrue(new Host("c","c",22,"u","env(PW)","/k/id",null).byKey());
    }
    @Test void clearingTheKeyFileDropsItsPassphrase() throws Exception {
        assertEquals("",HostDialog.secret("","enc2(kept)",true)); assertEquals("enc2(kept)",HostDialog.secret("","enc2(kept)",false)); assertEquals("new",Passwords.reveal(HostDialog.secret("new","enc2(kept)",false)));
    }
    @Test void theExampleIsValid() throws Exception { Files.copy(Path.of("resources/examples/cpu.xml"),file); assertEquals(2,store.read().hosts().size()); }
    @Test void aHostNeverPrintsItsPassword() { assertFalse(new Host("a","a",22,"u","hush",null,null).toString().contains("hush")); }
}
