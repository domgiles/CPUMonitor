package com.dom.cpumonitor.gui;

import com.dom.cpumonitor.LoadInfo;
import com.dom.cpumonitor.osmonitor.MonitoredServer;

import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;


import java.text.DecimalFormat;
import java.text.NumberFormat;

import java.util.logging.*;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;


public class SimpleIOChart extends JPanel implements Runnable, MonitorChartInterface {
  
  private static final Logger logger = Logger.getLogger(SimpleIOChart.class.getName());
  private ComplexPrettyChart utilityChart = new ComplexPrettyChart();
  private JLabel utilityChartLabel = new JLabel();
  private Thread thisThread = null;
  private MonitoredServer monitoredServer = null;
  private PrettyChart.LookAndFeel lookAndFeel = PrettyChart.LookAndFeel.WHITE;
  private MonitorChartInterface.State state = MonitorChartInterface.State.RUNNING;
  private MonitorChartInterface.State requestedState = MonitorChartInterface.State.RUNNING;
  private String chartLabel = "";
  private NumberFormat nf = NumberFormat.getInstance();
  private long refreshRate = 1000;
  private boolean dynamicallyReset = false;
  private LoadInfo lastReading = new LoadInfo(this);
  private final NumberFormat nf2 = new DecimalFormat("###,###,##0");

  private FormLayout mainLayout = new FormLayout("f:max(d;20dlu):g", "c:max(d;15dlu):g");

  public SimpleIOChart() {
    try {
      setUtilityChart(new ComplexPrettyChart(120, 3));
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

  public SimpleIOChart(MonitoredServer monitoredServer) {
    try {
      logger.finest("Initialising CPUChart");
      setUtilityChart(new ComplexPrettyChart(120, 2));
      //setChartLabel("IO");
      utilityChart.setDynamicallyReset(true);
      utilityChart.setMaxSetManually(false);
      utilityChart.setMinYVal(0);
      utilityChart.setColor(new Color[] {new Color(89, 131, 181),new Color(254, 231, 114) });
      jbInit();
      this.monitoredServer = monitoredServer;
      thisThread = new Thread(this);
    } catch (Exception e) {
      logger.log(Level.INFO,"Exception in IOChart(MonitoredServer) : ", e);
    }
  }

  public void run() {
    try {
      //getUtilityChart().setColor(new Color[] { new Color(254, 231, 114, 175), new Color(89, 131, 181, 175) });
      while (true) {
        switch (getState()) {
        case RUNNING:
          lastReading = monitoredServer.getLastReading();
          getUtilityChart().addMeasurement(convertIO(lastReading));
          setChartLabel(getTotalReading());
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
    }
  }

  private int maxBi = 0;
  private int maxBo = 0;

  protected void setMetrics() {
    LoadInfo li = monitoredServer.getLastReading();
    maxBi = (maxBi <= li.getBi()) ? li.getBi() : maxBi;
    maxBo = (maxBo <= li.getBo()) ? li.getBo() : maxBo;
  }
  
  private Integer getTotalReading() {
    Integer result = lastReading.getBi() + lastReading.getBo();
    return result;
  }

  protected Integer[] convertIO(LoadInfo io) {
    Integer[] value = new Integer[2];
    value[0] = io.getBi();
    value[1] = io.getBo();
    return value;
  }

  protected void jbInit() throws Exception {
    nf.setGroupingUsed(true);
    this.setLayout(mainLayout);
    utilityChartLabel.setText(chartLabel);
    utilityChartLabel.setFont(new Font("Lucida Sans", 0, 10));
    this.add(utilityChart, new CellConstraints(1, 1, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
    // utilityChart.setMaxYValue(100);
    this.setBackground(Color.white);
  }

  protected void setDynamicallyResetMaxValue(boolean value) {
    utilityChart.setDynamicallyReset(value);
  }

  protected void moveToRequestedState() {
    state = requestedState;
  }

  public void setChartLabel(Integer chartLabel) {
    utilityChart.setTitle(nf2.format(chartLabel));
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
      }
      break;
    }

  }

  public void setState(MonitorChartInterface.State state) {
    this.state = state;
  }

  public MonitorChartInterface.State getState() {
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
