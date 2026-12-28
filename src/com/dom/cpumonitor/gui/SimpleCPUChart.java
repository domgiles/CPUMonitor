package com.dom.cpumonitor.gui;

import com.dom.cpumonitor.LoadInfo;
import com.dom.cpumonitor.osmonitor.MonitoredServer;

import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;


import java.text.NumberFormat;

import java.util.logging.*;

import javax.swing.JLabel;
import javax.swing.JPanel;


public class SimpleCPUChart extends JPanel implements Runnable, MonitorChartInterface {

  private static final Logger logger = Logger.getLogger(SimpleCPUChart.class.getName());
  private ComplexPrettyChart utilityChart = new ComplexPrettyChart();
  private JLabel utilityChartLabel = new JLabel();
  private Thread thisThread = null;
  private MonitoredServer monitoredServer = null;
  private PrettyChart.LookAndFeel lookAndFeel = PrettyChart.LookAndFeel.WHITE;
  private MonitorChartInterface.State state = SimpleCPUChart.State.RUNNING;
  private MonitorChartInterface.State requestedState = MonitorChartInterface.State.RUNNING;
  private String chartLabel = "";
  private NumberFormat nf = NumberFormat.getInstance();
  private long refreshRate = 1000;
  private boolean dynamicallyReset = false;
  private LoadInfo lastReading = new LoadInfo(this);

  private FormLayout mainLayout = new FormLayout("f:max(d;20dlu):g", "c:max(d;15dlu):g");

  public SimpleCPUChart() {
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

  public SimpleCPUChart(MonitoredServer monitoredServer) {
    try {
      logger.finest("Initialising CPUChart");
      setUtilityChart(new ComplexPrettyChart(120, 3));
      utilityChart.setMaxYValue(100);
      utilityChart.setMinYVal(0);
      utilityChart.setColor(new Color[] { new Color(0, 255, 0), new Color(255, 0, 0), new Color(0, 0, 255) });
      setChartLabel(getTotalReading().toString());
      setDynamicallyResetMaxValue(false);
      jbInit();
      this.monitoredServer = monitoredServer;
      thisThread = new Thread(this);
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  public void run() {
    try {
      while (true) {
        switch (getState()) {
        case RUNNING:
          lastReading = monitoredServer.getLastReading();
          setChartLabel(getTotalReading().toString() + "%");
          getUtilityChart().addMeasurement(convertCPU(lastReading));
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

  //  protected void setMetrics(LoadInfo li) {
  //    //minLabel.setText(Integer.toString(utilityChart.getMinYVal()));
  //    systemLabel.setText(nf.format(li.getSys()) + "%");
  //    waitLabel.setText(nf.format(li.getWait()) + "%");
  //    userLabel.setText(nf.format(li.getUsr()) + "%");
  //  }

  private Integer[] convertCPU(LoadInfo cpu) {
    Integer[] value = new Integer[3];
    value[0] = cpu.getWait();
    value[1] = cpu.getSys();
    value[2] = cpu.getUsr();
    return value;
  }
  
  private Integer getTotalReading() {
    Integer result = lastReading.getSys() + lastReading.getUsr() + lastReading.getWait();
    return (result <= 100) ? result : 100;
  }

  protected void jbInit() throws Exception {
    nf.setGroupingUsed(true);
    this.setLayout(mainLayout);
    utilityChartLabel.setText(chartLabel);
    utilityChartLabel.setFont(new Font("Lucida Sans", 0, 10));
    this.add(utilityChart, new CellConstraints(1, 1, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
    utilityChart.setMaxYValue(100);
    this.setBackground(Color.white);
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
