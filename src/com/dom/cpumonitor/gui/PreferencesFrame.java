package com.dom.cpumonitor.gui;

import com.dom.cpumonitor.Preference;


import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import java.awt.Dimension;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;


import java.util.EventObject;
import java.util.logging.*;

import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;


public class PreferencesFrame extends JDialog {

  private static final Logger logger = Logger.getLogger(PreferencesFrame.class.getName());
  private FormLayout formLayout1 = new FormLayout("f:3dlu:n, f:max(d;20dlu):n, f:3dlu:n, f:max(d;20dlu):g, f:3dlu:n, f:max(d;20dlu):n, f:3dlu:n", "c:3dlu:n, c:max(d;15dlu):n, c:3dlu:n, c:max(d;15dlu):n, c:3dlu:n, c:max(d;15dlu):n, c:3dlu:n, c:max(d;15dlu):n, c:3dlu:n");
  private JLabel jLabel1 = new JLabel();
  private JSpinner refreshRateSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 10, 1));
  private JCheckBox rescaleIOChartsCheckBox = new JCheckBox();
  private Preference preferences = null;

  public PreferencesFrame(Preference preferences) {
    this.preferences = preferences;
    refreshRateSpinner = new JSpinner(new SpinnerNumberModel(preferences.getRefreshRate() / 1000, 1, 10, 1));
    rescaleIOChartsCheckBox.setSelected(preferences.isDynamicallyReset());
    try {
      jbInit();

    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  private void jbInit() throws Exception {
    this.setModal(true);
    this.getContentPane().setLayout(formLayout1);
    this.setTitle("Preferences");
    this.setSize(new Dimension(400, 150));
    jLabel1.setText("Refresh Rate (in seconds)");
    refreshRateSpinner.addChangeListener(new ChangeListener() {

          public void stateChanged(ChangeEvent e) {
            refreshRateSpinnerChange(e);
          }

        });
    rescaleIOChartsCheckBox.setHorizontalAlignment(SwingConstants.LEFT);
    rescaleIOChartsCheckBox.setMargin(new Insets(0, 0, 0, 0));
    rescaleIOChartsCheckBox.setText("Automatically resize the maximum Y value");
    rescaleIOChartsCheckBox.addActionListener(new ActionListener() {

          public void actionPerformed(ActionEvent e) {
            rescaleIOChartsCheckBoxStateChanged(e);
          }

        });
    this.getContentPane().add(jLabel1, new CellConstraints(2, 4, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    this.getContentPane().add(refreshRateSpinner, new CellConstraints(4, 4, 3, 1, CellConstraints.FILL, CellConstraints.CENTER));
    this.getContentPane().add(rescaleIOChartsCheckBox, new CellConstraints(2, 6, 5, 1, CellConstraints.FILL, CellConstraints.CENTER));
  }

  private void refreshRateSpinnerChange(EventObject e) {
   logger.finest("Refresh rate set to " + (Integer)refreshRateSpinner.getValue());
    preferences.setRefreshRate((Integer)refreshRateSpinner.getValue());
  }

  private void rescaleIOChartsCheckBoxStateChanged(ActionEvent e) {
    logger.finest("Rescale charts dynamically set to " + rescaleIOChartsCheckBox.isSelected());
    preferences.setDynamicallyReset(rescaleIOChartsCheckBox.isSelected());
  }

}
