package com.dom.cpumonitor;

import java.nio.file.*;
import java.util.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.*;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.validation.*;
import org.w3c.dom.*;
import org.xml.sax.*;

/**
 * The hosts in cpu.xml. Each change is made to the file as it is now, not to the copy read at startup, so hosts
 * edited by hand while the application runs are kept, along with any comments.
 */
final class HostsFile {
    static final String NAMESPACE="http://www.dominicgiles.com/cpumonitor",TITLE="CPU Monitor";
    record Contents(String title,List<Host> hosts) { }
    private interface Change { void apply(Document document,List<Element> nodes) throws Exception; }
    private final Path file;

    HostsFile(Path file) { this.file=file; }
    Path file() { return file; }

    /** Reads the hosts, scrambling any password that was typed in by hand. */
    synchronized Contents read() throws Exception {
        Document document=parse(); boolean changed=false;
        List<Host> hosts=new ArrayList<>(); Set<String> names=new HashSet<>();
        for(Element node:nodes(document)) {
            Host host=host(node); String scrambled;
            try { scrambled=Passwords.scramble(host.password()); }
            catch(java.security.GeneralSecurityException e) { scrambled=host.password(); } // Reported on the host itself, so the others still start.
            if(!scrambled.equals(host.password())) { set(document,node,"Password",scrambled); host=host.withPassword(scrambled); changed=true; }
            check(host); hosts.add(distinct(host,names));
        }
        if(changed) write(document);
        String title=document.getDocumentElement().getAttribute("Title");
        return new Contents(title.isBlank() ? TITLE : title,hosts);
    }
    /** Files from before hosts had names may list one address twice, so the second gets its login or a number as well. */
    private static Host distinct(Host host,Set<String> names) {
        String name=host.name();
        if(names.contains(name)) name=host.login();
        for(int i=2;names.contains(name);i++) name=host.name()+" ("+i+")";
        names.add(name);
        return new Host(name,host.address(),host.port(),host.username(),host.password(),host.privateKey(),host.comment());
    }
    static void check(Host host) throws ConfigurationException {
        if(host.name().isBlank() || host.address().isBlank()) throw new ConfigurationException("Every host needs a HostName.");
        if(host.username().isBlank()) throw new ConfigurationException(host.name()+" needs a Username.");
        if(host.port()<1 || host.port()>65535) throw new ConfigurationException(host.name()+" needs a Port from 1 to 65535.");
    }

    synchronized void add(Host host) throws Exception {
        check(host);
        change((document,nodes)->{ requireFreeName(nodes,host.name(),null); append(document,host); });
    }
    synchronized void replace(Host previous,Host host) throws Exception {
        check(host);
        change((document,nodes)->{
            Element node=find(nodes,previous); requireFreeName(nodes,host.name(),node);
            if(node==null) append(document,host); else fill(document,node,host);
        });
    }
    synchronized void remove(Host host) throws Exception {
        change((document,nodes)->{
            Element node=find(nodes,host); if(node==null) return;
            Node before=node.getPreviousSibling();
            if(before instanceof Text text && text.getData().isBlank()) node.getParentNode().removeChild(before);
            node.getParentNode().removeChild(node);
        });
    }
    private void change(Change change) throws Exception {
        Document document;
        if(Files.exists(file)) document=parse();
        else {
            document=builder().newDocument(); document.setXmlStandalone(true);
            Element root=document.createElementNS(NAMESPACE,"CPUMonitor"); root.setAttribute("Title",TITLE); document.appendChild(root);
        }
        change.apply(document,nodes(document)); write(document);
    }

    // -- Elements -------------------------------------------------------------

    private static List<Element> nodes(Document document) {
        List<Element> nodes=new ArrayList<>(); NodeList found=document.getDocumentElement().getElementsByTagNameNS(NAMESPACE,"MonitoredNode");
        for(int i=0;i<found.getLength();i++) nodes.add((Element)found.item(i));
        return nodes;
    }
    private static Host host(Element node) {
        String address=get(node,"HostName"),name=get(node,"DisplayName"),port=get(node,"Port");
        return new Host(name.isEmpty() ? address : name,address,port.isEmpty() ? Host.SSH : Integer.parseInt(port),get(node,"Username"),
            get(node,"Password"),get(node,"PrivateKey"),get(node,"Comment"));
    }
    private static Element child(Element node,String name) { return (Element)node.getElementsByTagNameNS(NAMESPACE,name).item(0); }
    private static String get(Element node,String name) { Element child=child(node,name); return child==null ? "" : child.getTextContent().trim(); }
    /** Sets or, for null, removes one part of a host. */
    private static void set(Document document,Element node,String name,String value) {
        Element child=child(node,name);
        if(value==null) {
            if(child==null) return;
            if(child.getPreviousSibling() instanceof Text text && text.getData().isBlank()) node.removeChild(text);
            node.removeChild(child); return;
        }
        if(child==null) {
            child=document.createElementNS(NAMESPACE,name);
            Node end=node.getLastChild() instanceof Text text && text.getData().isBlank() ? text : null;
            node.insertBefore(document.createTextNode("\n        "),end); node.insertBefore(child,end);
            if(end==null) node.appendChild(document.createTextNode("\n    "));
        }
        child.setTextContent(value);
    }
    private static void fill(Document document,Element node,Host host) {
        set(document,node,"DisplayName",host.name().equals(host.address()) ? null : host.name());
        set(document,node,"HostName",host.address()); set(document,node,"Port",host.port()==Host.SSH ? null : String.valueOf(host.port()));
        set(document,node,"Username",host.username()); set(document,node,"Password",host.password().isEmpty() ? null : host.password());
        set(document,node,"PrivateKey",host.privateKey()); set(document,node,"Comment",host.comment());
    }
    private static void append(Document document,Host host) {
        Element root=document.getDocumentElement(),node=document.createElementNS(NAMESPACE,"MonitoredNode");
        Node end=root.getLastChild() instanceof Text text && text.getData().isBlank() ? text : null;
        root.insertBefore(document.createTextNode("\n    "),end); root.insertBefore(node,end);
        if(end==null) root.appendChild(document.createTextNode("\n"));
        fill(document,node,host);
    }
    /** The same host as it is in the file. Its name may have been made distinct for the display, so that isn't enough. */
    private static Element find(List<Element> nodes,Host wanted) {
        Element near=null;
        for(Element node:nodes) {
            Host host=host(node);
            if(!host.address().equals(wanted.address()) || !host.username().equals(wanted.username()) || host.port()!=wanted.port()) continue;
            if(host.name().equals(wanted.name())) return node;
            if(near==null) near=node;
        }
        return near;
    }
    private static void requireFreeName(List<Element> nodes,String name,Element except) throws ConfigurationException {
        for(Element node:nodes) if(node!=except && host(node).name().equals(name))
            throw new ConfigurationException("The configuration file already has a host called "+name+". Choose another name.");
    }

    // -- XML ------------------------------------------------------------------

    private static DocumentBuilder builder() throws Exception {
        DocumentBuilderFactory factory=DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true); factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING,true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);
        DocumentBuilder builder=factory.newDocumentBuilder(); builder.setErrorHandler(STRICT); return builder;
    }
    private static final ErrorHandler STRICT=new ErrorHandler() {
        @Override public void warning(SAXParseException e) { }
        @Override public void error(SAXParseException e) throws SAXException { throw e; }
        @Override public void fatalError(SAXParseException e) throws SAXException { throw e; }
    };
    private Document parse() throws Exception {
        if(!Files.isRegularFile(file) || !Files.isReadable(file))
            throw new ConfigurationException("Cannot read configuration file: "+file+"\nUse -c <filename> to choose another one.");
        Document document;
        try(java.io.InputStream in=Files.newInputStream(file)) { document=builder().parse(in); }
        validate(document); return document;
    }
    private static void validate(Document document) throws Exception {
        java.net.URL resource=HostsFile.class.getClassLoader().getResource("schema/CPUMonitor.xsd");
        if(resource==null) throw new java.io.IOException("The CPU Monitor XML schema is missing");
        SchemaFactory factory=SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);
        factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD,""); factory.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");
        Validator validator=factory.newSchema(resource).newValidator(); validator.setErrorHandler(STRICT); validator.validate(new DOMSource(document));
    }
    private void write(Document document) throws Exception {
        validate(document);
        TransformerFactory factory=TransformerFactory.newInstance(); factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING,true);
        Transformer transformer=factory.newTransformer(); transformer.setOutputProperty(OutputKeys.ENCODING,"UTF-8");
        AtomicConfigurationFile.write(file,out->transformer.transform(new DOMSource(document),new StreamResult(out)));
    }
}
