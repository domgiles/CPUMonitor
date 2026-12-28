package com.dom.cpumonitor.gui;


import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;

import java.util.logging.*;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.TableCellRenderer;


public class ErrorPanel extends JPanel implements TableCellRenderer {
  
  private static final Logger logger = Logger.getLogger(ErrorPanel.class.getName());
  private JLabel hostnameLabel = new JLabel();
  private FormLayout overviewLayout = new FormLayout("f:3dlu:n, f:max(d;20dlu):n, f:3dlu:n, f:max(d;20dlu):g", "c:max(d;15dlu):g, c:2dlu:n, c:max(d;15dlu):g, c:1dlu:n");
  private JPanel detailsPanel = new JPanel();
  private FormLayout detailLayout = new FormLayout("f:max(d;20dlu):n, f:3dlu:n, f:max(d;20dlu):g, f:max(d;16px):n", "c:max(d;8dlu):n, c:max(d;8dlu):n, c:max(d;8dlu):n, c:max(d;8dlu):n, c:max(d;8dlu):n, c:max(d;8dlu):n");
  private JLabel cpuCountLabel = new JLabel();
  private JLabel cpuSpeedLabel = new JLabel();
  private JLabel procesorType = new JLabel();
  private JLabel memoryLabel = new JLabel();
  private PrettyChart.LookAndFeel lookAndFeel = PrettyChart.LookAndFeel.WHITE;
  private JLabel commentLabel = new JLabel();
  private JLabel hostname = new JLabel();
  private JLabel jLabel1 = new JLabel();
  private JLabel jLabel2 = new JLabel();
  private JLabel jLabel3 = new JLabel();
  private JLabel jLabel4 = new JLabel();
  private JLabel errorMessage = new JLabel();

  public ErrorPanel() {
    //super();
    try {
      jbInit();
    } catch (Exception e) {
      logger.log(Level.INFO,"Exception in ErrorPanel() : ", e);
    }
  }
  
  @Override
  public void paintComponent(Graphics g) {
    super.paintComponent(g); // paints everything else
    g.setColor(new Color(146, 146, 146, 125));
    g.drawLine(0, this.getHeight() - 1, this.getWidth(), this.getHeight() - 1);
    //g.drawLine((int)cpuChart.getLocation().getX() - 2, 0, (int)cpuChart.getLocation().getX() - 2, this.getHeight() - 1);
  }
  
  public ErrorPanel(String hostname, String em) {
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
        logger.finest("Setting LookAndFeel to Black");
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
        errorMessage.setFont(new Font("Arial", 0, 10));
        errorMessage.setForeground(new Color(45, 247, 14));
        commentLabel.setForeground(new Color(125, 255, 95));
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
    errorMessage.setText("Unexpected Error");
    hostnameLabel.setText("localhost");
    hostnameLabel.setFont(new Font("Lucida Sans", 1, 10));
    cpuCountLabel.setText("Unknown");
    cpuCountLabel.setFont(new Font("Lucida Sans", 0, 10));
    cpuSpeedLabel.setText("Unknown");
    cpuSpeedLabel.setFont(new Font("Lucida Sans", 0, 10));
    procesorType.setText("Unknown");
    procesorType.setFont(new Font("Lucida Sans", 0, 10));
    memoryLabel.setText("Unknown");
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
    this.add(detailsPanel, new CellConstraints(2, 1, 1, 3, CellConstraints.FILL, CellConstraints.CENTER));
    this.add(errorMessage, new CellConstraints(4, 1, 1, 3, CellConstraints.FILL, CellConstraints.CENTER));
  }

  public Component getTableCellRendererComponent(JTable table, Object value,
                                                 boolean isSelected,
                                                 boolean hasFocus, int row,
                                                 int column) {
    return (JPanel)value;
  }
}
