package com.dom.cpumonitor.gui;


import com.dom.cpumonitor.LoadInfo;
import com.dom.cpumonitor.osmonitor.MonitoredServer;

import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;

import java.util.logging.*;
import java.util.logging.Level;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;


public class MiniOverviewChart extends JPanel implements TableCellRenderer {

  private FormLayout overviewLayout = new FormLayout("f:3dlu:n, f:100px:n, f:max(d;20dlu):g, f:max(d;20dlu):g", "c:p:g");
  private SimpleCPUChart cpuChart = new SimpleCPUChart();
  private SimpleIOChart ioChart = new SimpleIOChart();
  //private JPanel detailsPanel = new JPanel();
  private FormLayout detailLayout = new FormLayout("f:100px:n", "c:max(d;8dlu):g");
  private JLabel hostnameLabel = new JLabel();
  private PrettyChart.LookAndFeel lookAndFeel = PrettyChart.LookAndFeel.WHITE;
  private MonitoredServer monitoredServer = null;
  private long refreshRate = 1000;
  private boolean dynamicallyReset = false;
  private static final Logger logger = Logger.getLogger(MiniOverviewChart.class.getName());

  public MiniOverviewChart() {
    try {
      jbInit();
    } catch (Exception e) {
      logger.log(Level.INFO,"Exception in MiniOverviewChart() : ", e);
    }
  }

  public LoadInfo getLoadInfo() {
    return monitoredServer.getLastReading();
  }

  @Override
  public void paintComponent(Graphics g) {
    super.paintComponent(g); // paints everything else
    g.setColor(new Color(146, 146, 146, 125));
    //g.drawLine(0, 0, this.getWidth(), this.getHeight() - 1);
    g.drawLine(0, this.getHeight() - 1, this.getWidth(), this.getHeight() - 1);
    g.drawLine((int)cpuChart.getLocation().getX() - 2, 0, (int)cpuChart.getLocation().getX() - 2, this.getHeight() - 1);
  }


  public void setLabels() {
    hostnameLabel.setText(monitoredServer.getHostname());
  }

  public MiniOverviewChart(MonitoredServer monitoredServer) {
    try {
      this.monitoredServer = monitoredServer;
      jbInit();
      ioChart = new SimpleIOChart(monitoredServer);
      cpuChart = new SimpleCPUChart(monitoredServer);
      this.add(cpuChart, new CellConstraints(3, 1, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
      this.add(ioChart, new CellConstraints(4, 1, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
      hostnameLabel.setText(monitoredServer.getHostname());
      cpuChart.play();
      ioChart.play();
    } catch (Exception e) {
      logger.log(Level.SEVERE,"Exception in MiniOverviewChart(monitoredServer) : ", e);
    }
  }

  public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
    //return (MiniOverviewChart)value;
    return (JPanel)value;
  }

  private void jbInit() throws Exception {
    this.setLayout(overviewLayout);
    //detailsPanel.setLayout(detailLayout);
    hostnameLabel.setText("localhost");
    hostnameLabel.setFont(new Font("Lucida Sans", 1, 10));
    this.add(hostnameLabel, new CellConstraints(2, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
  }

  public void setLookAndFeel(PrettyChart.LookAndFeel lookAndFeel) {

    ioChart.setLookAndFeel(lookAndFeel);
    cpuChart.setLookAndFeel(lookAndFeel);

    this.lookAndFeel = lookAndFeel;
    switch (lookAndFeel) {
    case WHITE:
      {
        this.setBackground(Color.white);
//        detailsPanel.setBackground(Color.white);
//        for (Component component: detailsPanel.getComponents()) {
//          if (component instanceof JLabel) {
//            component.setForeground(Color.black);
//            component.setFont(new Font("Arial", 1, 10));
//          }
//        }

      }
      break;
    case BLACK:
      {
        this.setBackground(Color.black);
        hostnameLabel.setForeground(new Color(45, 247, 14));
        hostnameLabel.setFont(new Font("Arial", 1, 10));
//        detailsPanel.setBackground(Color.black);
//        for (Component component: detailsPanel.getComponents()) {
//          if (component instanceof JLabel) {
//            component.setForeground(new Color(45, 247, 14));
//            component.setFont(new Font("Arial", 1, 10));
//          }
//        }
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
    cpuChart.setDynamicallyReset(dynamicallyReset);
    ioChart.setDynamicallyReset(dynamicallyReset);
  }

  public boolean isDynamicallyReset() {
    return dynamicallyReset;
  }

}
