package com.dom.cpumonitor;

import com.formdev.flatlaf.*;
import java.awt.Color;
import java.awt.Window;
import java.util.*;
import java.util.concurrent.TimeUnit;
import javax.swing.*;

/** The white and black looks, shared with the SwingBench tools. Components read colours as they paint, so a switch is live. */
final class Theme {
    enum Appearance {
        WHITE("White"), BLACK("Black"), SYSTEM("Match the system");
        final String label;
        Appearance(String label) { this.label=label; }
    }
    /** ok and bad are a status pill's text; the dot, fill and line around it follow. */
    record Palette(boolean dark,Color ground,Color panel,Color card,Color border,Color line,Color text,Color muted,
                   Color accent,Color selection,Color track,Color field,
                   Color ok,Color okDot,Color okFill,Color okLine,Color bad,Color badDot,Color badFill,Color badLine,
                   Map<String,Color> series) { }

    /** Buttons keep the same blue and red in both looks; white text is readable on each. */
    static final Color PRIMARY=new Color(0x2370B8), DANGER=new Color(0xD32222);

    private static final Palette WHITE=new Palette(false,c(0xF2F2F2),c(0xFFFFFF),c(0xFFFFFF),c(0xC9CCD1),c(0xE4E6E9),c(0x111418),c(0x5F6670),
        c(0x2370B8),c(0xE6F0F9),c(0xEEF0F2),c(0xFFFFFF),
        c(0x067647),c(0x17B26A),c(0xE8F7EF),c(0xA6DEC2),c(0xB42318),c(0xD92D20),c(0xFDECEA),c(0xF2B8B2),
        seriesColours(0x7C3AED,0x2370B8));
    private static final Palette BLACK=new Palette(true,c(0x000000),c(0x08090A),c(0x0C0E10),c(0x2E3339),c(0x1E2226),c(0xECEEF0),c(0x9BA3AD),
        c(0x5AA6EE),c(0x10273D),c(0x1A1E22),c(0x121518),
        c(0x4ADE80),c(0x4ADE80),c(0x0C2417),c(0x1F5C38),c(0xF87171),c(0xF87171),c(0x2A0F0F),c(0x6B2525),
        seriesColours(0x9A6BFF,0x4C97DB));
    private static Palette current=WHITE;

    private Theme() { }
    private static Color c(int rgb) { return new Color(rgb); }

    /** Every part of every chart. CPU green and I/O blue match Database Time Monitor; the two darkest are lifted on black. */
    private static Map<String,Color> seriesColours(int write,int memory) {
        Map<String,Color> colours=new LinkedHashMap<>();
        colours.put("User",c(0x22C55E)); colours.put("System",c(0xF97316)); colours.put("I/O wait",c(0x3B82F6)); colours.put("Stolen",c(0xEC4899));
        colours.put("Read",c(0x06B6D4)); colours.put("Write",c(write));
        colours.put("Memory in use",c(memory));
        colours.put("Running",c(0x22C55E)); colours.put("Blocked",c(0x3B82F6));
        colours.put("Swapped in",c(0xF59E0B)); colours.put("Swapped out",c(0xEF4444));
        return Collections.unmodifiableMap(colours);
    }

    static Palette now() { return current; }
    static Color series(String name) { return current.series().get(name); }

    /** Installs the look and redraws every open window. Call on the Swing event thread. */
    static void apply(Appearance appearance,boolean systemDark) {
        boolean dark=appearance==Appearance.BLACK || (appearance==Appearance.SYSTEM && systemDark);
        current=dark ? BLACK : WHITE;
        Palette p=current;
        for(String key:List.of("Panel.background","OptionPane.background","PopupMenu.background","MenuItem.background","FileChooser.background"))
            UIManager.put(key,p.panel());
        for(String key:List.of("Table.background","TableHeader.background","Viewport.background","ScrollPane.background","ScrollBar.track"))
            UIManager.put(key,p.card());
        for(String key:List.of("TextField.background","PasswordField.background","TextPane.background","CheckBox.icon.background"))
            UIManager.put(key,p.field());
        for(String key:List.of("Label.foreground","OptionPane.messageForeground","Table.foreground","TextField.foreground","PasswordField.foreground",
                "TextPane.foreground","CheckBox.foreground","MenuItem.foreground","ToolTip.foreground","Button.foreground"))
            UIManager.put(key,p.text());
        for(String key:List.of("Label.disabledForeground","TableHeader.foreground","TextField.placeholderForeground"))
            UIManager.put(key,p.muted());
        for(String key:List.of("Component.borderColor","PopupMenu.borderColor","Button.borderColor","CheckBox.icon.borderColor"))
            UIManager.put(key,p.border());
        for(String key:List.of("Component.focusedBorderColor","Button.focusedBorderColor","Button.default.background","Button.default.focusedBackground"))
            UIManager.put(key,PRIMARY);
        UIManager.put("Button.default.foreground",Color.WHITE);
        UIManager.put("Button.background",p.field());
        UIManager.put("Table.selectionBackground",p.selection());
        UIManager.put("Table.selectionForeground",p.text());
        UIManager.put("Table.selectionInactiveBackground",p.selection());
        UIManager.put("Table.selectionInactiveForeground",p.text());
        UIManager.put("MenuItem.selectionBackground",p.selection());
        UIManager.put("MenuItem.selectionForeground",p.text());
        UIManager.put("ToolTip.background",p.card());
        UIManager.put("ScrollBar.thumb",p.border());
        UIManager.put("ScrollBar.width",12);
        UIManager.put("ScrollPane.border",BorderFactory.createEmptyBorder());
        if(dark) FlatDarculaLaf.install(); else FlatIntelliJLaf.install();
        FlatLaf.updateUI();
        for(Window window:Window.getWindows()) decorate(window);
    }

    /** Asks macOS to draw the title bar to match; other systems ignore it. */
    static void decorate(Window window) {
        if(window instanceof RootPaneContainer container)
            container.getRootPane().putClientProperty("apple.awt.windowAppearance",current.dark() ? "NSAppearanceNameDarkAqua" : "NSAppearanceNameAqua");
    }

    /** Runs a short system command: call off the Swing event thread once the window is open. White when it can't tell. */
    static boolean systemIsDark() {
        String os=System.getProperty("os.name","").toLowerCase(Locale.ROOT);
        if(os.contains("mac")) return output("defaults","read","-g","AppleInterfaceStyle").contains("Dark");
        if(os.contains("windows")) return output("reg","query","HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
            "/v","AppsUseLightTheme").trim().endsWith("0x0");
        return output("gsettings","get","org.gnome.desktop.interface","color-scheme").contains("dark");
    }
    private static String output(String... command) {
        Process process=null;
        try {
            process=new ProcessBuilder(command).redirectErrorStream(true).start();
            process.getOutputStream().close();
            if(!process.waitFor(2,TimeUnit.SECONDS)) return "";
            return new String(process.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
        } catch(java.io.IOException e) { return ""; }
        catch(InterruptedException e) { Thread.currentThread().interrupt(); return ""; }
        finally { if(process!=null) process.destroy(); }
    }
}
