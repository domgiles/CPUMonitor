package com.dom.cpumonitor.gui;


import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;


public class ChartTestHarness extends JFrame implements Runnable{
  
  ComplexPrettyChart cpc = new ComplexPrettyChart();
  //private FormLayout mainFormLayout = new FormLayout("f:max(d;20dlu):g", "c:p:n, c:p:n, c:p:n, c:max(d;15dlu):g");


  private JPanel jPanel1 = new JPanel();
  private FormLayout formLayout1 = new FormLayout("f:max(d;20dlu):g", "c:max(d;15dlu):n, c:max(d;15dlu):g, c:max(d;15dlu):n");
  private JLabel jLabel1 = new JLabel();
  Thread thisThread = null;

  public ChartTestHarness() {
    super();
    cpc = new ComplexPrettyChart(120,3);
    try {
      jbInit();
    } catch (Exception e) {
      e.printStackTrace();
    }
    this.setSize(700, 200);
    this.setVisible(true);
    thisThread = new Thread(this);
    thisThread.start();
  }
  
  public void run() {
    while(true) {
      try {
        cpc.addMeasurement(new Integer[] {31,15,3});
        thisThread.sleep(1000);
      } catch (Exception e) {
        // TODO: Add catch code
        e.printStackTrace();
      }
    }
  }

  public static void main(String[] args) {
    ChartTestHarness chartTestHarness = new ChartTestHarness();
  }

  private void jbInit() throws Exception {
    //this.getContentPane().setLayout(mainFormLayout);
    jPanel1.setLayout(formLayout1);
    jLabel1.setText("jLabel1");
    jPanel1.add(jLabel1, new CellConstraints(1, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    jPanel1.add(cpc, new CellConstraints(1, 2, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
    this.getContentPane().add(jPanel1, null);
  }
}
