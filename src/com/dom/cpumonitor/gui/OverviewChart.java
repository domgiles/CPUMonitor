package com.dom.cpumonitor.gui;


import com.dom.cpumonitor.LoadInfo;
import com.dom.cpumonitor.gui.PrettyChart.LookAndFeel;
import com.dom.cpumonitor.osmonitor.MonitoredServer;

import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;

import java.util.logging.*;
import java.util.logging.Level;

import javax.swing.ImageIcon;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;


public class OverviewChart extends JPanel implements TableCellRenderer {

  private FormLayout overviewLayout = new FormLayout("f:3dlu:n, f:max(d;20dlu):n, f:3dlu:n, f:max(d;20dlu):g", "c:max(d;15dlu):g, c:2dlu:n, c:max(d;15dlu):g, c:1dlu:n");
  private CPUChart cpuChart = new CPUChart();
  private IOChart ioChart = new IOChart();
  private JPanel detailsPanel = new JPanel();
  private FormLayout detailLayout = new FormLayout("f:max(d;20dlu):n, f:3dlu:n, f:max(d;20dlu):g, f:max(d;16px):n", "c:max(d;8dlu):n, c:max(d;8dlu):n, c:max(d;8dlu):n, c:max(d;8dlu):n, c:max(d;8dlu):n, c:max(d;8dlu):n");
  private JLabel hostname = new JLabel();
  private JLabel jLabel1 = new JLabel();
  private JLabel jLabel2 = new JLabel();
  private JLabel jLabel3 = new JLabel();
  private JLabel jLabel4 = new JLabel();
  private JLabel hostnameLabel = new JLabel();
  private JLabel cpuCountLabel = new JLabel();
  private JLabel cpuSpeedLabel = new JLabel();
  private JLabel procesorType = new JLabel();
  private JLabel memoryLabel = new JLabel();
  private LookAndFeel lookAndFeel = LookAndFeel.WHITE;
  private JLabel commentLabel = new JLabel();
  private JLabel osIconLabel = new JLabel();
  private ImageIcon iconLinux = new ImageIcon();
  private ImageIcon iconApple = new ImageIcon();
  private MonitoredServer monitoredServer = null;
  private long refreshRate = 1000;
  private boolean dynamicallyReset = false;
  private static final Logger logger = Logger.getLogger(OverviewChart.class.getName());

  public OverviewChart() {
    try {
      //      loadIcons();
      jbInit();
    } catch (Exception e) {
      logger.log(Level.INFO,"Exception in OverviewChart() : ", e);
    }
  }

  public LoadInfo getLoadInfo() {
    return monitoredServer.getLastReading();
  }

  @Override
  public void paintComponent(Graphics g) {
    super.paintComponent(g); // paints everything else
    g.setColor(new Color(146, 146, 146, 125));
    g.drawLine(0, this.getHeight() - 1, this.getWidth(), this.getHeight() - 1);
    g.drawLine((int)cpuChart.getLocation().getX() - 2, 0, (int)cpuChart.getLocation().getX() - 2, this.getHeight() - 1);
  }

  //  private void loadIcons() {
  //    ClassLoader cl = this.getClass().getClassLoader();
  //    iconLinux = new ImageIcon(cl.getResource("linux.png"));
  //    osIconLabel.setIcon(iconLinux);
  //  }

  private void setIcons(MonitoredServer monitoredServer) {
    MonitoredServer.OperatingSystem os = monitoredServer.getOperatingSystem();
    switch (os) {
    case Linux:
      osIconLabel.setIcon(iconLinux);
      break;
    case MacOS:
      osIconLabel.setIcon(iconApple);
      break;
    default:
      break;
    }

  }

  public void setLabels() {
    hostnameLabel.setText(monitoredServer.getHostname());
    cpuCountLabel.setText(Integer.toString(monitoredServer.getCPUCount()));
    cpuSpeedLabel.setText(monitoredServer.getProcessorSpeed());
    procesorType.setText(monitoredServer.getProcessorType());
    memoryLabel.setText(monitoredServer.getMemory());
    commentLabel.setText(monitoredServer.getComment());
  }

  public OverviewChart(MonitoredServer monitoredServer) {
    try {
      this.monitoredServer = monitoredServer;
      jbInit();
      //setIcons(monitoredServer);
      ioChart = new IOChart(monitoredServer);
      cpuChart = new CPUChart(monitoredServer);
      this.add(cpuChart, new CellConstraints(4, 1, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
      this.add(ioChart, new CellConstraints(4, 3, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
      hostnameLabel.setText(monitoredServer.getHostname());
      cpuCountLabel.setText(Integer.toString(monitoredServer.getCPUCount()));
      cpuSpeedLabel.setText(monitoredServer.getProcessorSpeed());
      procesorType.setText(monitoredServer.getProcessorType());
      memoryLabel.setText(monitoredServer.getMemory());
      cpuChart.play();
      ioChart.play();
    } catch (Exception e) {
      logger.log(Level.INFO,"Exception in OverviewChart(monitoredServer) : ", e);
    }
  }

  public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
    return (JPanel)value;
  }

  private void jbInit() throws Exception {
//    ClassLoader cl = this.getClass().getClassLoader();
//    iconLinux = new ImageIcon(cl.getResource("linux.png"));
//    iconApple = new ImageIcon(cl.getResource("macos.png"));
    this.setLayout(overviewLayout);
    this.setBackground(Color.black);
    detailsPanel.setLayout(detailLayout);
    detailsPanel.setBackground(Color.white);
    detailsPanel.setPreferredSize(new Dimension(150, 78));
    jLabel1.setText("CPU Count");
    jLabel1.setFont(new Font("Lucida Sans", 0, 10));
    jLabel2.setText("Memory");
    jLabel2.setFont(new Font("Lucida Sans", 0, 10));
    jLabel3.setText("CPU Speed");
    jLabel3.setFont(new Font("Lucida Sans", 0, 10));
    jLabel4.setText("Procesor Type");
    jLabel4.setFont(new Font("Lucida Sans", 0, 10));
    hostnameLabel.setText("localhost");
    hostnameLabel.setFont(new Font("Lucida Sans", 1, 10));
    cpuCountLabel.setText("1");
    cpuCountLabel.setFont(new Font("Lucida Sans", 0, 10));
    cpuSpeedLabel.setText("1Ghz");
    cpuSpeedLabel.setFont(new Font("Lucida Sans", 0, 10));
    procesorType.setText("Pentium");
    procesorType.setFont(new Font("Lucida Sans", 0, 10));
    memoryLabel.setText("1GB");
    memoryLabel.setFont(new Font("Lucida Sans", 0, 10));
    commentLabel.setText("Comment");
    commentLabel.setFont(new Font("Lucida Sans", 0, 10));
    //    osIconLabel.setBackground(Color.black);
    //    osIconLabel.setForeground(Color.red);
    //    osIconLabel.setOpaque(true);
    //    osIconLabel.setIcon(iconLinux);
    //osIconLabel.setIcon(iconLinux);
    detailsPanel.add(hostname, new CellConstraints(1, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    detailsPanel.add(jLabel1, new CellConstraints(1, 3, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    detailsPanel.add(jLabel2, new CellConstraints(1, 6, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    detailsPanel.add(jLabel3, new CellConstraints(1, 4, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    detailsPanel.add(jLabel4, new CellConstraints(1, 5, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    detailsPanel.add(hostnameLabel, new CellConstraints(1, 1, 3, 1, CellConstraints.FILL, CellConstraints.CENTER));
    detailsPanel.add(cpuCountLabel, new CellConstraints(3, 3, 2, 1, CellConstraints.FILL, CellConstraints.CENTER));
    detailsPanel.add(cpuSpeedLabel, new CellConstraints(3, 4, 2, 1, CellConstraints.FILL, CellConstraints.CENTER));
    detailsPanel.add(procesorType, new CellConstraints(3, 5, 2, 1, CellConstraints.FILL, CellConstraints.CENTER));
    detailsPanel.add(memoryLabel, new CellConstraints(3, 6, 2, 1, CellConstraints.FILL, CellConstraints.CENTER));
    detailsPanel.add(commentLabel, new CellConstraints(1, 2, 3, 1, CellConstraints.FILL, CellConstraints.CENTER));
    detailsPanel.add(osIconLabel, new CellConstraints(4, 1, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
    this.add(detailsPanel, new CellConstraints(2, 1, 1, 3, CellConstraints.FILL, CellConstraints.CENTER));
  }

  public void setLookAndFeel(PrettyChart.LookAndFeel lookAndFeel) {

    ioChart.setLookAndFeel(lookAndFeel);
    cpuChart.setLookAndFeel(lookAndFeel);

    this.lookAndFeel = lookAndFeel;
    switch (lookAndFeel) {
    case WHITE:
      {
        this.setBackground(Color.white);
        detailsPanel.setBackground(Color.white);
        for (Component component: detailsPanel.getComponents()) {
          if (component instanceof JLabel) {
            component.setForeground(Color.black);
            component.setFont(new Font("Arial", 1, 10));
          }
        }

      }
      break;
    case BLACK:
      {
        this.setBackground(Color.black);
        detailsPanel.setBackground(Color.black);
        for (Component component: detailsPanel.getComponents()) {
          if (component instanceof JLabel) {
            component.setForeground(new Color(45, 247, 14));
            component.setFont(new Font("Arial", 1, 10));
          }
        }
        jLabel1.setFont(new Font("Arial", 0, 10));
        jLabel2.setFont(new Font("Arial", 0, 10));
        jLabel3.setFont(new Font("Arial", 0, 10));
        jLabel4.setFont(new Font("Arial", 0, 10));
        commentLabel.setForeground(new Color(125, 255, 95));
      }
      break;
    }
  }

  public PrettyChart.LookAndFeel getLookAndFeel() {
    return lookAndFeel;
  }

  public void setRefreshRate(long refreshRate) {
    this.refreshRate = refreshRate;
    cpuChart.setRefreshRate(refreshRate);
    ioChart.setRefreshRate(refreshRate);
  }

  public long getRefreshRate() {
    return refreshRate;
  }

  public MonitoredServer getMonitoredServer() {
    return monitoredServer;
  }

  public void setDynamicallyReset(boolean dynamicallyReset) {
    this.dynamicallyReset = dynamicallyReset;
    //cpuChart.setDynamicallyReset(dynamicallyReset);
    ioChart.setDynamicallyReset(dynamicallyReset);
  }

  public boolean isDynamicallyReset() {
    return dynamicallyReset;
  }

}
