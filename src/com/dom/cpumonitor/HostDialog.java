package com.dom.cpumonitor;

import java.awt.*;
import java.io.File;
import java.nio.file.*;
import java.util.List;
import java.util.function.*;
import javax.swing.*;

/** Adds a host to the display, or changes one that's there. Connecting and saving happen off the Swing event thread. */
final class HostDialog extends JDialog {
    interface Save { void save(Host host) throws Exception; }
    interface Test { Facts connect(Host host) throws Exception; }
    enum Login { PASSWORD("Password"), KEY("SSH key"); final String label; Login(String label) { this.label=label; } }

    final JTextField name=new JTextField(),address=new JTextField(),port=new JTextField(),user=new JTextField(),key=new JTextField(),comment=new JTextField();
    final JPasswordField password=new JPasswordField(),passphrase=new JPasswordField();
    final JCheckBox trust=new JCheckBox("Trust its new key");
    final Ui.Segments<Login> login;
    final Note note=new Note();
    private final CardLayout ways=new CardLayout();
    private final JPanel way=Ui.clear(ways);
    private final Host previous;
    private final Predicate<String> nameTaken;
    private final Save save;
    private final Test test;
    private final Consumer<Host> saved;
    private final Ui.Button check,accept;

    /**
     * @param previous the host being changed, or null to add one
     * @param keyChanged its identity key isn't the one seen before, so offer to accept the new one
     */
    HostDialog(Window owner,Host previous,boolean keyChanged,Path file,Predicate<String> nameTaken,Save save,Consumer<Host> saved) {
        this(owner,previous,keyChanged,file,nameTaken,save,HostPoller::test,saved);
    }
    HostDialog(Window owner,Host previous,boolean keyChanged,Path file,Predicate<String> nameTaken,Save save,Test test,Consumer<Host> saved) {
        super(owner,previous==null ? "Add a host" : "Edit "+previous.name(),ModalityType.APPLICATION_MODAL);
        this.previous=previous; this.nameTaken=nameTaken; this.save=save; this.test=test; this.saved=saved;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE); Theme.decorate(this);
        placeholder(name,"Same as the host"); placeholder(address,"db1.example.com"); placeholder(port,"22"); placeholder(user,"oracle");
        placeholder(key,"Your standard key"); placeholder(passphrase,"Only if the key has one"); placeholder(comment,"Optional, such as RAC node 1");
        Login first=previous!=null && previous.byKey() ? Login.KEY : Login.PASSWORD;
        if(previous!=null) {
            name.setText(previous.name()); address.setText(previous.address()); port.setText(previous.port()==Host.SSH ? "" : String.valueOf(previous.port()));
            user.setText(previous.username()); key.setText(previous.privateKey()); comment.setText(previous.comment());
            if(!previous.password().isEmpty()) placeholder(first==Login.KEY ? passphrase : password,"Unchanged");
        }
        login=new Ui.Segments<>(List.of(Login.values()),value->value.label,first,this::show);

        Ui.Column body=new Ui.Column(14); body.setBorder(Ui.pad(18,20,18,20));
        JPanel where=Ui.clear(new BorderLayout(14,0)); where.add(field("Host",address,null),BorderLayout.CENTER);
        JPanel gate=field("Port",port,null); gate.setPreferredSize(new Dimension(84,gate.getPreferredSize().height)); where.add(gate,BorderLayout.EAST);
        body.add(where); body.add(pair(field("Name",name,null),field("Username",user,null)));
        JPanel choice=Ui.clear(new BorderLayout(0,5)); choice.add(Ui.text("Log in with",0,Font.BOLD),BorderLayout.NORTH); choice.add(login,BorderLayout.CENTER); body.add(choice);
        JPanel keyLine=Ui.clear(new BorderLayout(8,0)); keyLine.add(key,BorderLayout.CENTER); keyLine.add(new Ui.Button("Browse\u2026",null,Ui.Kind.PLAIN,this::browse),BorderLayout.EAST);
        JPanel withKey=Ui.clear(new BorderLayout(14,0)); withKey.add(field("Private key file",key,keyLine),BorderLayout.CENTER);
        JPanel phrase=field("Passphrase",passphrase,null); phrase.setPreferredSize(new Dimension(180,phrase.getPreferredSize().height)); withKey.add(phrase,BorderLayout.EAST);
        way.add(field("Password",password,null),Login.PASSWORD.name()); way.add(withKey,Login.KEY.name()); body.add(way); show(first);
        body.add(Ui.muted("Saved scrambled, not encrypted. Use env(NAME) to read it from an environment variable.",-2));
        body.add(field("Description",comment,null));
        trust.setOpaque(false);
        if(keyChanged) {
            JPanel changed=Ui.clear(new BorderLayout(0,3)); changed.add(trust,BorderLayout.NORTH);
            Note why=new Note(); why.setBorder(Ui.pad(0,24,0,0)); changed.add(why,BorderLayout.CENTER); body.add(changed);
            why.say("The host is showing a different identity key from last time. That\u2019s normal after a rebuild. Otherwise another machine may be answering in its place.",false);
        }
        note.say(" ",false); body.add(note);

        check=new Ui.Button("Test connection",null,Ui.Kind.PLAIN,()->run(true));
        accept=new Ui.Button(previous==null ? "Add host" : "Save",null,Ui.Kind.PRIMARY,()->run(false));
        Ui.Surface header=new Ui.Surface(new BorderLayout(12,0),()->Theme.now().panel(),"b"); header.setBorder(Ui.pad(11,20,12,20));
        JPanel titles=Ui.clear(new GridLayout(2,1,0,1)); titles.add(Ui.text(getTitle(),1,Font.BOLD)); titles.add(Ui.muted("Saved in "+file.getFileName(),-1));
        header.add(new JLabel(new Ui.Mark(28)),BorderLayout.WEST); header.add(titles,BorderLayout.CENTER);
        Ui.Surface footer=new Ui.Surface(new BorderLayout(),()->Theme.now().panel(),"t"); footer.setBorder(Ui.pad(12,20,12,20));
        footer.add(check,BorderLayout.WEST); footer.add(Ui.row(8,new Ui.Button("Cancel",null,Ui.Kind.TOOL,this::dispose),accept),BorderLayout.EAST);
        Ui.Surface content=new Ui.Surface(new BorderLayout(),()->Theme.now().panel(),"");
        content.add(header,BorderLayout.NORTH); content.add(body,BorderLayout.CENTER); content.add(footer,BorderLayout.SOUTH);
        setContentPane(content); getRootPane().setDefaultButton(accept);
        getRootPane().registerKeyboardAction(event->dispose(),KeyStroke.getKeyStroke("ESCAPE"),JComponent.WHEN_IN_FOCUSED_WINDOW);
        Ui.fix(content,520); pack(); setResizable(false); setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(address::requestFocusInWindow);
    }
    private void show(Login login) { ways.show(way,login.name()); }

    /** What's wrong with the form, or null. The first problem's field takes the focus. */
    String problem() {
        if(text(address).isEmpty()) return at(address,"Enter the host\u2019s name or IP address.");
        if(text(address).matches(".*[\\s@/].*")) return at(address,"Enter just the host, such as db1.example.com. The username and port have their own boxes.");
        if(!text(port).isEmpty() && !(text(port).matches("\\d{1,5}") && port()>=1 && port()<=65535)) return at(port,"The port is a number from 1 to 65535. It\u2019s usually 22.");
        String called=called();
        if((previous==null || !called.equals(previous.name())) && nameTaken.test(called)) return at(name,"There\u2019s already a host called "+called+". Give this one another name.");
        if(text(user).isEmpty()) return at(user,"Enter the username to log in as.");
        boolean byKey=login.selected()==Login.KEY; JPasswordField field=byKey ? passphrase : password; String typed=new String(field.getPassword());
        if(byKey) {
            if(text(key).isEmpty()) return typed.isEmpty() ? null : at(key,"Choose the key file this passphrase is for.");
            Path file=Path.of(keyPath());
            if(!Files.isRegularFile(file) || !Files.isReadable(file)) return at(key,"The key file can\u2019t be read.");
            if(file.toString().endsWith(".pub")) return at(key,"That\u2019s the public key. Choose the private one, usually the same name without .pub.");
        } else if(typed.isEmpty() && !keepsSecret()) return at(password,"Enter the password.");
        try { Passwords.reveal(typed); }
        catch(IllegalArgumentException e) { return at(field,e.getMessage()+"."); }
        catch(java.security.GeneralSecurityException e) { return at(field,"That scrambled password can\u2019t be read. Type the password itself."); }
        return null;
    }
    /** An empty password box keeps the old one, as long as it's still the same way of logging in. */
    private boolean keepsSecret() { return previous!=null && !previous.password().isEmpty() && previous.byKey()==(login.selected()==Login.KEY); }
    private int port() { return text(port).isEmpty() ? Host.SSH : Integer.parseInt(text(port)); }
    private String called() { String called=text(name).replaceAll("\\s+"," "); return called.isEmpty() ? text(address) : called; }
    private String keyPath() { String path=text(key); return path.startsWith("~/") ? System.getProperty("user.home")+path.substring(1) : path; }
    /** What to save as the password. The standard keys take none: a passphrase kept from an earlier key would read as a password. */
    static String secret(String typed,String kept,boolean standardKeys) throws java.security.GeneralSecurityException { return standardKeys ? "" : typed.isEmpty() ? kept : Passwords.scramble(typed); }
    /** The form as a host. */
    private Host host(String typed,boolean byKey) throws Exception {
        String secret=secret(typed,keepsSecret() ? previous.password() : "",byKey && text(key).isEmpty());
        // A name left as the old address follows the host to its new one.
        String called=previous!=null && called().equals(previous.address()) && previous.name().equals(previous.address()) ? text(address) : called();
        return new Host(called,text(address),port(),text(user),secret,byKey && !text(key).isEmpty() ? keyPath() : null,text(comment));
    }
    Host host() throws Exception { boolean byKey=login.selected()==Login.KEY; return host(new String((byKey ? passphrase : password).getPassword()),byKey); }
    private static String text(JTextField field) { return field.getText()==null ? "" : field.getText().trim(); }
    private static String at(JComponent field,String message) { field.requestFocusInWindow(); return message; }

    private void run(boolean testing) {
        String problem=problem();
        if(problem!=null) { note.say(problem,true); return; }
        check.setEnabled(false); accept.setEnabled(false);
        note.say(testing ? "Connecting to "+text(address)+"\u2026" : "Saving\u2026",false);
        Host host;
        try { host=host(); } catch(Exception e) { finish(e); return; }
        boolean forget=trust.isSelected();
        new SwingWorker<Facts,Void>() {
            @Override protected Facts doInBackground() throws Exception {
                if(forget) SshHost.forget(host);
                if(testing) return test.connect(host);
                save.save(host); return null;
            }
            @Override protected void done() {
                try {
                    Facts facts=get(); finish(null);
                    if(testing) note.say("Connected. "+facts.summary(),false);
                    else { dispose(); saved.accept(host); } // Once written to the file it belongs on the display, even if the dialog was closed meanwhile.
                }
                catch(InterruptedException e) { Thread.currentThread().interrupt(); }
                catch(java.util.concurrent.ExecutionException e) { finish(e.getCause()); }
            }
        }.execute();
    }
    private void finish(Throwable failure) { check.setEnabled(true); accept.setEnabled(true); if(failure!=null) note.say(ErrorReporter.describe(failure),true); }
    private void browse() {
        File ssh=new File(System.getProperty("user.home"),".ssh"),start=text(key).isEmpty() ? ssh : new File(keyPath()).getParentFile();
        JFileChooser chooser=new JFileChooser(start); chooser.setFileHidingEnabled(false);
        if(chooser.showOpenDialog(this)==JFileChooser.APPROVE_OPTION) key.setText(chooser.getSelectedFile().getAbsolutePath());
    }
    private static void placeholder(JTextField field,String text) { field.putClientProperty("JTextField.placeholderText",text); }
    private static JPanel pair(JComponent left,JComponent right) { JPanel pair=Ui.clear(new GridLayout(1,2,14,0)); pair.add(left); pair.add(right); return pair; }
    private static JPanel field(String title,JComponent input,JComponent line) {
        JPanel field=Ui.clear(new BorderLayout(0,5)); JLabel label=Ui.text(title,0,Font.BOLD); label.setLabelFor(input);
        input.setPreferredSize(new Dimension(120,30));
        field.add(label,BorderLayout.NORTH); field.add(line==null ? input : line,BorderLayout.CENTER); return field;
    }
    /** A line or two of small text that wraps. */
    static final class Note extends JTextArea {
        private boolean bad;
        Note() { setEditable(false); setFocusable(false); setLineWrap(true); setWrapStyleWord(true); setColumns(40); setRows(2); }
        @Override public void updateUI() { super.updateUI(); setOpaque(false); setFont(Ui.font(-1,Font.PLAIN)); if(getBorder()==null || !(getBorder() instanceof javax.swing.border.EmptyBorder)) setBorder(Ui.pad(0,0,0,0)); }
        @Override public void setBounds(int x,int y,int width,int height) {
            boolean changed=width!=getWidth(); super.setBounds(x,y,width,height);
            if(changed) javax.swing.SwingUtilities.invokeLater(this::revalidate); // Wrapped text knows its height once it has a width.
        }
        @Override public Color getForeground() { return bad ? Theme.now().bad() : Theme.now().muted(); }
        void say(String text,boolean bad) { this.bad=bad; setText(text); repaint(); }
    }
}
