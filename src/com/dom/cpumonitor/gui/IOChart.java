package com.dom.cpumonitor.gui;

import com.dom.cpumonitor.LoadInfo;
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


public class IOChart extends JPanel implements Runnable, MonitorChartInterface {

  private static final Logger logger = Logger.getLogger(IOChart.class.getName());
  private JPanel chartMetricsPanel = new JPanel();
  private ComplexPrettyChart utilityChart = new ComplexPrettyChart();
  private JLabel jLabel1 = new JLabel();
  private JLabel jLabel2 = new JLabel();
  private JLabel jLabel3 = new JLabel();
  private JLabel readLabel = new JLabel();
  private JLabel readMaxLabel = new JLabel();
  private JLabel writeLabel = new JLabel();
  private JLabel utilityChartLabel = new JLabel();
  private Thread thisThread = null;
  private MonitoredServer monitoredServer = null;
  private PrettyChart.LookAndFeel lookAndFeel = PrettyChart.LookAndFeel.WHITE;
  private State state = MonitorChartInterface.State.RUNNING;
  private State requestedState = MonitorChartInterface.State.RUNNING;
  private String chartLabel = "";
  private NumberFormat nf = NumberFormat.getInstance();
  private long refreshRate = 1000;
  private boolean dynamicallyReset = false;

  private FormLayout mainLayout = new FormLayout("f:3dlu:n, f:90px:n, f:3dlu:n, f:max(d;20dlu):g", "c:max(d;15dlu):g");
  private FormLayout chartMetricsFormLayout = new FormLayout("f:max(d;20dlu):n, f:max(p;20dlu):g", "c:max(d;7dlu):n, c:max(d;7dlu):n, c:max(d;7dlu):n, c:max(d;7dlu):n");
  private JLabel jLabel4 = new JLabel();
  private JLabel writeMaxLabel = new JLabel();

  public IOChart() {
    try {
      setUtilityChart(new ComplexPrettyChart(120, 2));
      jbInit();
      thisThread = new Thread(this);
    } catch (Exception e) {
      logger.log(Level.INFO,"Exception in IOChart() : ", e);
    }
  }

  public void setDynamicallyReset(boolean dynamicallyReset) {
    this.dynamicallyReset = dynamicallyReset;
    utilityChart.setDynamicallyReset(dynamicallyReset);
  }

  public boolean isDynamicallyReset() {
    return dynamicallyReset;
  }

  public IOChart(MonitoredServer monitoredServer) {
    try {
      logger.finest("Initialising CPUChart");
      setUtilityChart(new ComplexPrettyChart(120, 2));
      setChartLabel("IO");
      utilityChart.setDynamicallyReset(false);
      utilityChart.setMaxSetManually(false);
      utilityChart.setMinYVal(0);
      utilityChart.setColor(new Color[] {  new Color(89, 131, 181), new Color(254, 231, 114) });
      //setDynamicallyResetMaxValue(false);
      jbInit();
      this.monitoredServer = monitoredServer;
      thisThread = new Thread(this);
    } catch (Exception e) {
      logger.log(Level.INFO,"Exception in IOChart(MonitoredServer) : ", e);
    }
  }

  public void run() {
    try {
      //getUtilityChart().setColor(new Color[] { new Color(89, 131, 181), new Color(254, 231, 114) });
      while (true) {
        switch (getState()) {
        case RUNNING:
          getUtilityChart().addMeasurement(convertIO(monitoredServer.getLastReading()));
          setMetrics();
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
      logger.log(Level.INFO,"Exception in run() : ", e);
    } catch (Error err) {
      logger.log(Level.INFO,"Error in run() : ", err);
    }
  }

  private int maxBi = 0;
  private int maxBo = 0;

  protected void setMetrics() {
    LoadInfo li = monitoredServer.getLastReading();
    maxBi = (maxBi <= li.getBi()) ? li.getBi() : maxBi;
    maxBo = (maxBo <= li.getBo()) ? li.getBo() : maxBo;
    readMaxLabel.setText(nf.format(maxBi));
    writeMaxLabel.setText(nf.format(maxBo));
    readLabel.setText(nf.format(li.getBi()));
    writeLabel.setText(nf.format(li.getBo()));
  }

  protected Integer[] convertIO(LoadInfo io) {
    Integer[] value = new Integer[2];
    value[0] = io.getBi();
    value[1] = io.getBo();
    return value;
  }

  protected void jbInit() throws Exception {
    nf.setGroupingUsed(true);
    jLabel4.setText("Write Max");
    writeMaxLabel.setText("0");
    writeMaxLabel.setHorizontalAlignment(SwingConstants.RIGHT);
    this.setLayout(mainLayout);
    utilityChartLabel.setText(chartLabel);
    utilityChartLabel.setFont(new Font("Lucida Sans", 0, 10));
    chartMetricsPanel.setLayout(chartMetricsFormLayout);
    chartMetricsPanel.setBackground(new Color(231, 231, 231));
    chartMetricsPanel.setMaximumSize(new Dimension(2147483647, 45));
    chartMetricsPanel.setPreferredSize(new Dimension(200, 48));
    readLabel.setText("0");
    readLabel.setHorizontalAlignment(SwingConstants.RIGHT);
    readMaxLabel.setText("0");
    readMaxLabel.setHorizontalAlignment(SwingConstants.RIGHT);
    writeLabel.setText("0");
    writeLabel.setHorizontalAlignment(SwingConstants.RIGHT);
    jLabel1.setText("Read");
    jLabel2.setText("Read Max");
    jLabel3.setText("Write");
    jLabel1.setFont(new Font("Arial", 0, 9));
    jLabel2.setFont(new Font("Arial", 0, 9));
    jLabel3.setFont(new Font("Arial", 0, 9));
    jLabel4.setFont(new Font("Arial", 0, 9));
    readLabel.setFont(new Font("Arial", 0, 9));
    readMaxLabel.setFont(new Font("Arial", 0, 9));
    writeLabel.setFont(new Font("Arial", 0, 9));
    writeMaxLabel.setFont(new Font("Arial", 0, 9));
    chartMetricsPanel.add(jLabel1, new CellConstraints(1, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(jLabel2, new CellConstraints(1, 2, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(jLabel3, new CellConstraints(1, 3, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(readLabel, new CellConstraints(2, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(readMaxLabel, new CellConstraints(2, 2, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(writeLabel, new CellConstraints(2, 3, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(jLabel4, new CellConstraints(1, 4, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    chartMetricsPanel.add(writeMaxLabel, new CellConstraints(2, 4, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    this.add(chartMetricsPanel, new CellConstraints(2, 1, 1, 1, CellConstraints.CENTER, CellConstraints.CENTER));
    this.add(utilityChart, new CellConstraints(4, 1, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
    //utilityChart.setMaxYValue(100);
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
