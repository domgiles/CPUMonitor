package com.dom.cpumonitor.gui;


import com.google.common.collect.Iterables;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.image.BufferedImage;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.logging.*;


public class ComplexPrettyChart extends PrettyChart {
  
  private static final Logger logger = Logger.getLogger(ComplexPrettyChart.class.getName());

  Color[] colors = new Color[] { Color.red, Color.green, Color.blue, Color.orange, Color.cyan, Color.magenta, Color.yellow, Color.pink };

  private List<LinkedList<Integer>> dataSets = new ArrayList<LinkedList<Integer>>();
  int dataSetSize = 2;

  public ComplexPrettyChart() {
    super();
  }

  public ComplexPrettyChart(int initialSize, int dataSetCount) {
    super();
    initData(initialSize, dataSetCount);
  }

  public void setLookandFeel(LookAndFeel lookAndFeel) {
    super.setLookandFeel(lookAndFeel);
  }

  public void setColor(Color[] colors) {
    this.colors = colors;
  }

  protected void init(int initialSize, int dataSetCount) {
    initData(initialSize, dataSetCount);
  }

  protected void init(int initialSize, int dataSetCount, Color[] colors) {
    this.colors = colors;
    initData(initialSize, dataSetCount);
  }

  private void initData(int initialSize, int dataSetCount) {
    itemsToDisplay = initialSize;
    for (int i = 0; i < dataSetCount; i++) {
      LinkedList<Integer> ll = new LinkedList<Integer>();
      dataSets.add(ll);
      for (int x = 0; x < initialSize; x++) {
        ll.add(new Integer(0));
      }
    }
    super.setMaxYVal(new Integer(0));
  }

  public void addMeasurement(Integer[] dataArray) throws Exception {

    int valueTotal = 0;
    for (int v : dataArray) {
      valueTotal += v;
    }
    if (!isMaxSetManually()) {
      maxYVal = (maxYVal < valueTotal) ? valueTotal : maxYVal;
    }
    maxYVal = (maxYVal < minYVal) ? minYVal : maxYVal;

    int pointer = 0;
    int previousValue = 0;

    Integer firstEntriesValue = dataSets.get(dataSets.size() -1).getFirst();   
    
    for (Integer newValue : dataArray) {
      int currValue = newValue;
      LinkedList<Integer> data = dataSets.get(pointer++);
      currValue += previousValue;
      data.add(currValue);
      data.removeFirst();
      previousValue = currValue;
    }

    pointer = 0;
    if (isDynamicallyReset()) {
      //Syslog.debug(this, "isDynamicallyReset() = " + isDynamicallyReset() + " maxYVal = " + maxYVal + " FirstEntry = " + firstEntriesValue);
      if (firstEntriesValue == maxYVal.intValue()) {
        //Syslog.debug(this, "Removing the max Y Value from the list, Scanning the list for a new one.");
        maxYVal = 0;
        int pointInTimeVal = 0;
        for (int i = 0; i < dataSets.get(0).size(); i++) {
          pointInTimeVal = dataSets.get(dataSets.size() -1).get(i);
          maxYVal = (maxYVal < pointInTimeVal) ? pointInTimeVal : maxYVal;
        }
      }
    }


    currentValue = valueTotal;
    //Syslog.debug(this,"Total = " + valueTotal);
    calculateOffsets();
    calcRatios();
    repaint();
  }

  public void paint(Graphics g) {
    try {
      if (width > 0 && height > 0) {
        //g.setColor(Color.WHITE);
        g.setColor(getChartBackgroundColor());
        g.fillRect(0, 0, width, height);
        int colorCode = 0;
        ((Graphics2D)g).setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        for (LinkedList data : Iterables.reverse(dataSets)) {
          Shape graphShape = createGraphShape(data);
          BufferedImage graphImage = colourGraph(g, graphShape, colors[colorCode++]);
          g.drawImage(graphImage, 0, 0, null);
        }
        drawGrid((Graphics2D)g);
        if (isDrawCurrentValue()) {
          drawCurrentValue((Graphics2D)g);
        }
      }
    } catch (Exception e) {
      logger.log(Level.INFO,"Unexpected Exception in paint() : ", e);
    }
  }

}
