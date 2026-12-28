package com.dom.cpumonitor.gui;

import com.dom.cpumonitor.gui.PrettyChart.LookAndFeel;

import java.awt.Graphics;
import java.awt.Graphics2D;


public class StyledMultiBarChart extends SimpleMultiBarChart {

  int seperator = 0;

  public StyledMultiBarChart() {
    init(50);
  }

  public StyledMultiBarChart(int dataSetSize, int barWidth) {
    setBarWidth(barWidth);
    setDataSetSize(dataSetSize);
    init(50);
  }

  public void setLookandFeel(LookAndFeel lookAndFeel) {
    super.setLookandFeel(lookAndFeel);
  }

  protected void drawData(Graphics g, double normRatio) {

    int xOffset = 0;

    for (int i = 0; i < getData().size(); i++) {

      Integer[] dataValues = (Integer[])getData().get(i);
      int valueTotal = 0;
      for (Integer v: dataValues) {
        valueTotal += v;
      }
      int yOffset = this.getHeight();

      for (int x = 0; x < dataValues.length; x++) {
        int dataValue = dataValues[x];
        if (dataValue != 0) {
          int normalizedValue = (int)((double)dataValues[x] * normRatio);
          g.setColor(this.getColors()[x]);
          g.fill3DRect(xOffset, (yOffset - normalizedValue), getBarWidth(), normalizedValue, false);
          yOffset = yOffset - normalizedValue;
        }
      }
      xOffset = xOffset + getBarWidth();

    }
  }

  protected void drawCurrentValue(Graphics2D g) {
  }

}
