package com.dom.cpumonitor.gui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.Rectangle2D;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.NoSuchElementException;


public class SimpleMultiBarChart extends SimpleChart {

  Color[] colors = null;
  int dataSetSize = 2;

  public SimpleMultiBarChart() {

  }

  public SimpleMultiBarChart(int dataSetSize) {
    this.dataSetSize = dataSetSize;
    this.init(200);
  }

  public void setColor(Color[] colors) {
    this.colors = colors;
  }

  protected void init(int initialSize) {
    setData(new LinkedList());
    for (int i = 0; i < initialSize; i++) {
      Integer[] data = new Integer[dataSetSize];
      Arrays.fill(data, new Integer(0));
      getData().add(data);
    }
    setMaxYVal(new Integer(0));
  }

  protected synchronized void resizeDataArray(int newSize) {
    int currentSize = getData().size();
    if (newSize > currentSize) {
      for (int i = 0; i < (newSize - currentSize); i++) {
        Integer[] data = new Integer[dataSetSize];
        Arrays.fill(data, new Integer(0));
        getData().addFirst(data);
      }
    } else {
      for (int i = 0; i < (currentSize - newSize); i++) {
        getData().removeLast();
      }
    }
  }

  public void addMeasurement(Integer[] value) {

    int valueTotal = 0;
    for (int v: value) {
      valueTotal += v;
    }
    //if (!isMaxSetManually()) {
    setMaxYVal((getMaxYVal() < valueTotal) ? valueTotal : getMaxYVal());
    setMinYVal((getMinYVal() > valueTotal) ? valueTotal : getMinYVal());
    //}
    getData().add(value);
    // The following code supports dynamic resizing
    if (isDynamicallyReset()) {
      Integer[] firstValue = (Integer[])getData().getFirst();
      int firstTotal = 0;
      for (int v: firstValue) {
        firstTotal += v;
      }
      getData().removeFirst();
      if (firstTotal == getMaxYVal()) {
        checkForNewMax();
      }
    } else {
      getData().removeFirst();
    }
    repaint();
  }

  private void checkForNewMax() {
    int valueTotal = 0;
    setMaxYValue(0);
    for (int i = 0; i < getData().size(); i++) {
      Integer[] value = (Integer[])getData().get(i);
      valueTotal = 0;
      for (int v: value) {
        valueTotal += v;
      }
      setMaxYVal((getMaxYVal() < valueTotal) ? valueTotal : getMaxYVal());
      setMinYVal((getMinYVal() > valueTotal) ? valueTotal : getMinYVal());
    }
  }

  public Integer getCurrentYVal() {
    Integer[] d = (Integer[])getData().getLast();
    int valueTotal = 0;
    for (int v: d) {
      valueTotal += v;
    }
    return valueTotal;
  }

  protected void drawData(Graphics g, double normRatio) {
    for (int i = 0; i < getData().size(); i++) {

      Integer[] dataValue = (Integer[])getData().get(i);
      int valueTotal = 0;
      for (Integer v: dataValue) {
        valueTotal += v;
      }
      if (valueTotal > 0) {
        int previousValue = this.getHeight();
        for (int x = 0; x < dataValue.length; x++) {
          int normalizedValue = (int)((double)dataValue[x] * normRatio);
          int drawTo = previousValue - normalizedValue;
          g.setColor(colors[x]);
          g.drawLine(i, previousValue, i, drawTo);
          previousValue = drawTo;
        }
      }
    }
  }

  protected void drawCurrentValue(Graphics2D g) {
    try {
      g.setColor(Color.black);
      int valueTotal = 0;
      for (Integer v: (Integer[])getData().getLast()) {
        valueTotal += v;
      }
      String currentLoad = Integer.toString(valueTotal);
      FontRenderContext frc = g.getFontRenderContext();
      Rectangle2D bounds = dataFont.getStringBounds(currentLoad, frc);
      LineMetrics metrics = dataFont.getLineMetrics(currentLoad, frc);
      float width = (float)bounds.getWidth(); // The width of our text
      float lineheight = metrics.getHeight(); // Total line height
      float ascent = metrics.getAscent(); // Top of text to baseline
      float x0 = (float)(getWidth() - width) / 2;
      float y0 = (float)(getHeight() - lineheight) / 2 + ascent;
      g.setFont(dataFont);
      g.drawString(currentLoad, x0, y0);
    } catch (NoSuchElementException nse) {
    }
  }

  protected void setColors(Color[] colors) {
    this.colors = colors;
  }

  protected Color[] getColors() {
    return colors;
  }

  public void setDataSetSize(int dataSetSize) {
    this.dataSetSize = dataSetSize;
  }

  public int getDataSetSize() {
    return dataSetSize;
  }

}
