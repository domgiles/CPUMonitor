package com.dom.cpumonitor.gui;


import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import java.awt.Color;
import java.awt.Font;

import java.util.logging.*;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.Border;



public class StatsDetail extends JPanel {

  private FormLayout formLayout1 = new FormLayout("f:2dlu:n, f:12px:n, f:2dlu:n, f:max(d;10dlu):n, f:2dlu:n, f:max(d;10dlu):n, f:2dlu:n", "c:p:n");
  private MyJLabel keyLabel = new MyJLabel();
  private JLabel descriptionField = new JLabel();
  private JLabel valueLabel = new JLabel();
  private Color keyColor = new Color(0, 165, 165);
  private Border myBorder = BorderFactory.createLineBorder(Color.black, 1);
  private static final Logger logger = Logger.getLogger(StatsDetail.class.getName());

  public StatsDetail() {
    try {
      jbInit();
    } catch (Exception e) {
     logger.log(Level.INFO,"Unexpected Exception", e);
    }
  }

  public void setValue(String value) {
    valueLabel.setText(value);
  }

  public void setDescription(String value) {
    descriptionField.setText(value);
  }

  public void setkeyColor(Color value) {
    keyLabel.setBackground(value);
    myBorder = BorderFactory.createLineBorder(value, 1);
    keyLabel.setBorder(myBorder);
  }

  @ Override
  public void setFont(Font font) {
    super.setFont(font);
    if (keyLabel != null)
      keyLabel.setFont(font);
    if (valueLabel != null)
      valueLabel.setFont(font);
  }
  
  @ Override
  public void setForeground(Color color) {
    logger.finest("setForeground(Color color) got called : " + color.toString());
    super.setForeground(color);
    if (keyLabel != null)
      keyLabel.setForeground(color);
    if (valueLabel != null)
      valueLabel.setForeground(color);
  }

  private void jbInit() throws Exception {
    this.setLayout(formLayout1);
    this.setOpaque(true);
    keyLabel.setBackground(keyColor);
    keyLabel.setOpaque(true);
    keyLabel.setBorder(myBorder);
    descriptionField.setText("Description");
    descriptionField.setFont(new Font("Lucida Grande", 0, 9));
    valueLabel.setText("Value");
    //valueLabel.setFont(new Font("Lucida Grande", 0, 9));
    this.add(keyLabel, new CellConstraints(2, 1, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
    this.add(descriptionField, new CellConstraints(4, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    this.add(valueLabel, new CellConstraints(6, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
  }

}
