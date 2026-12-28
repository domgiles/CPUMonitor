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

import java.text.NumberFormat;

import java.util.logging.*;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;


public class CPUChart extends JPanel implements Runnable, MonitorChartInterface {

  private static final Logger logger = Logger.getLogger(CPUChart.class.getName());
  private JPanel chartMetricsPanel = new JPanel();
  private ComplexPrettyChart utilityChart = new ComplexPrettyChart();
  private JLabel jLabel1 = new JLabel();
  private JLabel jLabel2 = new JLabel();
  private JLabel jLabel3 = new JLabel();
  private JLabel userLabel = new JLabel();
  private JLabel systemLabel = new JLabel();
  private JLabel waitLabel = new JLabel();
  private JLabel utilityChartLabel = new JLabel();
  private Thread thisThread = null;
  private MonitoredServer monitoredServer = null;
  private LookAndFeel lookAndFeel = LookAndFeel.WHITE;
  private State state = CPUChart.State.RUNNING;
  private State requestedState = MonitorChartInterface.State.RUNNING;
  private String chartLabel = "";
  private NumberFormat nf = NumberFormat.getInstance();
  private long refreshRate = 1000;
  private boolean dynamicallyReset = false;

  private FormLayout mainLayout = new FormLayout("f:3dlu:n, f:90px:n, f:3dlu:n, f:max(d;20dlu):g", "c:max(d;15dlu):g");
  private FormLayout chartMetricsFormLayout = new FormLayout("f:max(d;20dlu):n, f:max(p;20dlu):g", "c:max(d;7dlu):n, c:max(d;7dlu):n, c:max(d;7dlu):n");

  public CPUChart() {
    try {
      setUtilityChart(new ComplexPrettyChart(120, 3));
      jbInit();
      thisThread = new Thread(this);
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  public void setDynamicallyReset(boolean dynamicallyReset) {
    this.dynamicallyReset = dynamicallyReset;
    utilityChart.setDynamicallyReset(dynamicallyReset);
  }

  public boolean isDynamicallyReset() {
    return dynamicallyReset;
  }

  public CPUChart(MonitoredServer monitoredServer) {
    try {
      logger.finest("Initialising CPUChart");
      setUtilityChart(new ComplexPrettyChart(120, 3));
      utilityChart.setMaxYValue(100);
      utilityChart.setMinYVal(0);
      utilityChart.setColor(new Color[] { new Color(0, 255, 0), new Color(255, 0, 0), new Color(0, 0, 255) });
      setChartLabel("CPU");
      setDynamicallyResetMaxValue(false);
      jbInit();
      this.monitoredServer = monitoredServer;
      thisThread = new Thread(this);
    } catch (Exception e) {
      logger.log(Level.INFO,"Error starting CPU Chart", e);
    } catch (Error err) {
      logger.log(Level.INFO,"Error starting CPU Chart", err);
    }
  }

  public void run() {
    try {
      while (true) {
        switch (getState()) {
        case RUNNING:

          LoadInfo li = monitoredServer.getLastReading();
          getUtilityChart().addMeasurement(convertCPU(li));
          setMetrics(li);

          break;

        case STOPPED:
          setDoingNothing();
          break;
        case DOINGNOTHING:
          thisThread.sleep(refreshRate);
        }
        thisThread.sleep(refreshRate);
        moveToRequestedState();
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  protected void setMetrics(LoadInfo li) {
    //minLabel.setText(Integer.toString(utilityChart.getMinYVal()));
    systemLabel.setText(nf.format(li.getSys()) + "%");
    waitLabel.setText(nf.format(li.getWait()) + "%");
    userLabel.setText(nf.format(li.getUsr()) + "%");
  }

  private Integer[] convertCPU(LoadInfo cpu) {
    Integer[] value = new Integer[3];
    value[0] = cpu.getWait();
    value[1] = cpu.getSys();
    value[2] = cpu.getUsr();
    return value;
  }

  protected void jbInit() throws Exception {
    nf.setGroupingUsed(true);
    this.setLayout(mainLayout);
    utilityChartLabel.setText(chartLabel);
    utilityChartLabel.setFont(new Font("Lucida Sans", 0, 10));
    chartMetricsPanel.setLayout(chartMetricsFormLayout);
    chartMetricsPanel.setBackground(new Color(231, 231, 231));
    chartMetricsPanel.setMaximumSize(new Dimension(2147483647, 45));
    chartMetricsPanel.setPreferredSize(new Dimension(200, 36));
    userLabel.setText("0");
    userLabel.setHorizontalAlignment(SwingConstants.RIGHT);
    systemLabel.setText("0");
    systemLabel.setHorizontalAlignment(SwingConstants.RIGHT);
    waitLabel.setText("0");
    waitLabel.setHorizontalAlignment(SwingConstants.RIGHT);
    jLabel1.setText("User");
    jLabel2.setText("System");
    jLabel3.setText("Wait");
    jLabel1.setFont(new Font("Arial", 0, 9));
    jLabel2.setFont(new Font("Arial", 0, 9));
    jLabel3.setFont(new Font("Arial", 0, 9));
    userLabel.setFont(new Font("Arial", 0, 9));
    systemLabel.setFont(new Font("Arial", 0, 9));
    waitLabel.setFont(new Font("Arial", 0, 9));
    chartMetricsPanel.add(jLabel1, new CellConstraints(1, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(jLabel2, new CellConstraints(1, 2, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(jLabel3, new CellConstraints(1, 3, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(userLabel, new CellConstraints(2, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(systemLabel, new CellConstraints(2, 2, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(waitLabel, new CellConstraints(2, 3, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    this.add(chartMetricsPanel, new CellConstraints(2, 1, 1, 1, CellConstraints.CENTER, CellConstraints.CENTER));
    this.add(utilityChart, new CellConstraints(4, 1, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
    utilityChart.setMaxYValue(100);
    this.setBackground(Color.white);
    this.setPreferredSize(new Dimension(100, 35));
    this.setMinimumSize(new Dimension(100, 35));
  }

  protected void setDynamicallyResetMaxValue(boolean value) {
    utilityChart.setDynamicallyReset(value);
  }

  protected void moveToRequestedState() {
    state = requestedState;
  }

  public void setChartLabel(String chartLabel) {
    utilityChart.setTitle(chartLabel);
  }

  public void setLookAndFeel(PrettyChart.LookAndFeel lookAndFeel) {

    utilityChart.setLookandFeel(lookAndFeel);

    this.lookAndFeel = lookAndFeel;
    switch (lookAndFeel) {
    case WHITE:
      {
        this.setBackground(Color.white);
        for (Component component: this.getComponents()) {
          if (component instanceof JLabel) {
            component.setForeground(Color.black);
            component.setFont(new Font("Arial", 1, 10));
          }
        }
        chartMetricsPanel.setBackground(Color.white);
        for (Component component: chartMetricsPanel.getComponents()) {
          if (component instanceof JLabel) {
            component.setForeground(Color.black);
            component.setFont(new Font("Arial", 1, 9));
          }
        }
      }
      break;
    case BLACK:
      {
        this.setBackground(Color.black);
        for (Component component: this.getComponents()) {
          if (component instanceof JLabel) {
            component.setForeground(new Color(45, 247, 14));
            component.setFont(new Font("Arial", 1, 10));
          }
        }
        chartMetricsPanel.setBackground(Color.black);
        for (Component component: chartMetricsPanel.getComponents()) {
          if (component instanceof JLabel) {
            component.setForeground(new Color(45, 247, 14));
            component.setFont(new Font("Arial", 1, 9));
          }
        }

      }
      break;
    }

  }

  public void setState(State state) {
    this.state = state;
  }

  public State getState() {
    return state;
  }

  public void setUtilityChart(ComplexPrettyChart utilityChart) {
    this.utilityChart = utilityChart;
  }

  public ComplexPrettyChart getUtilityChart() {
    return utilityChart;
  }

  protected void setDoingNothing() {
    state = MonitorChartInterface.State.DOINGNOTHING;
  }

  public void play() {
    logger.finest("Got start");
    thisThread.start();
  }

  public void setRefreshRate(long refreshRate) {
    this.refreshRate = refreshRate;
  }

  public long getRefreshRate() {
    return refreshRate;
  }

}
