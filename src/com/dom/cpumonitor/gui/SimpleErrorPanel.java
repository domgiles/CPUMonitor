package com.dom.cpumonitor.gui;

import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;

import java.util.logging.*;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;

public class SimpleErrorPanel extends JPanel implements TableCellRenderer {
  
  private static final Logger logger = Logger.getLogger(SimpleErrorPanel.class.getName());
  private JLabel hostnameLabel = new JLabel();
  private JLabel errorMessage = new JLabel();
  private FormLayout overviewLayout = new FormLayout("f:3dlu:n, f:100px:n, f:max(d;20dlu):g, f:max(d;20dlu):g", "c:p:g");
  private PrettyChart.LookAndFeel lookAndFeel = PrettyChart.LookAndFeel.WHITE;
  
  public SimpleErrorPanel() {
    //super();
    try {
      jbInit();
    } catch (Exception e) {
      logger.log(Level.INFO,"Exception in MiniOverviewChart() : ", e);
    }
  }
  
  @Override
  public void paintComponent(Graphics g) {
    super.paintComponent(g); // paints everything else
    g.setColor(new Color(146, 146, 146, 125));
    //g.drawLine(0, 0, this.getWidth(), this.getHeight() - 1);
    g.drawLine(0, this.getHeight() - 1, this.getWidth(), this.getHeight() - 1);
    //g.drawLine((int)cpuChart.getLocation().getX() - 2, 0, (int)cpuChart.getLocation().getX() - 2, this.getHeight() - 1);
  }
  
  public SimpleErrorPanel(String hostname, String em) {
    super();
    try {
      jbInit();
      hostnameLabel.setText(hostname);
      errorMessage.setText(em);
      logger.finest("Successfully created ErrorPanel");
    } catch (Exception e) {
      logger.log(Level.INFO,"Exception in ErrorPanel() : ", e);
    }
  }
  
  public void setErrorMessage(String text) {
    errorMessage.setText(text);
  }
  
  
  public void setLookAndFeel(PrettyChart.LookAndFeel lookAndFeel) {


    this.lookAndFeel = lookAndFeel;
    switch (lookAndFeel) {
    case WHITE:
      {
        this.setBackground(Color.white);

      }
      break;
    case BLACK:
      {
        this.setBackground(Color.black);
        hostnameLabel.setForeground(new Color(45, 247, 14));
        hostnameLabel.setFont(new Font("Arial", 1, 10));
        errorMessage.setForeground(new Color(45, 247, 14));
        errorMessage.setFont(new Font("Arial", 1, 10));
      }
      break;
    }
  }

  public PrettyChart.LookAndFeel getLookAndFeel() {
    return lookAndFeel;
  }

  

//  public ErrorPanel(boolean b) {
//    super(b);
//  }
//
//  public ErrorPanel(LayoutManager layoutManager) {
//    super(layoutManager);
//  }
//
//  public ErrorPanel(LayoutManager layoutManager, boolean b) {
//    super(layoutManager, b);
//  }
  
  private void jbInit() throws Exception {
    this.setLayout(overviewLayout);
    //detailsPanel.setLayout(detailLayout);
    hostnameLabel.setText("localhost");
    errorMessage.setText("Unable to connect to server");
    hostnameLabel.setFont(new Font("Lucida Sans", 1, 10));
    this.add(hostnameLabel, new CellConstraints(2, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    this.add(errorMessage, new CellConstraints(3, 1, 2, 1, CellConstraints.FILL, CellConstraints.CENTER));
  }

  public Component getTableCellRendererComponent(JTable table, Object value,
                                                 boolean isSelected,
                                                 boolean hasFocus, int row,
                                                 int column) {
    return (JPanel)value;
  }
}
