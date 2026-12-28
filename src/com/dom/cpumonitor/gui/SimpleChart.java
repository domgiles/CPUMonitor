package com.dom.cpumonitor.gui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;


import java.util.LinkedList;
import java.util.logging.*;
import java.util.NoSuchElementException;


import javax.swing.JPanel;
import com.dom.cpumonitor.gui.PrettyChart.LookAndFeel;

public class SimpleChart extends JPanel implements Runnable {

//  public enum LookAndFeel {
//
//    BLACK,
//    WHITE,
//    ;
//
//  }

  private int barWidth = 1;
  private boolean firstRendering = true;
  private Thread thisThread = null;
  private LinkedList<Integer> data = new LinkedList<Integer>();
  private Integer maxYVal = new Integer(0);
  private Integer minYVal = new Integer(Integer.MAX_VALUE);
  private boolean maxSetManually = false;
  private boolean dynamicallyReset = false;
  private boolean isTransulcent = true;
  private Color fontColor = Color.black;
  private Color chartStrokeColor = new Color(255, 0, 0, 125);
  private Color chartColor = Color.white;
  private Color gridColor = new Color(146, 146, 146, 125);
  private String title = null;
  protected BasicStroke solidLine = new BasicStroke(1.0f);
  protected Font dataFont = new Font("Arial", Font.PLAIN, 11);
  private LookAndFeel lookAndFeel = PrettyChart.LookAndFeel.WHITE;
  private static final Logger logger = Logger.getLogger(SimpleChart.class.getName());

  private final BasicStroke dashedLine = new BasicStroke(1.0f, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER, 10.0f, new float[] { 2.0f, 4.0f }, 0.0f);

  public SimpleChart() {
    try {
      init(200);
      thisThread = new Thread(this);
      thisThread.start();
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  public void setLookandFeel(LookAndFeel lookAndFeel) {
    this.lookAndFeel = lookAndFeel;
    switch (lookAndFeel) {
    case BLACK:
      {
        setChartColor(Color.black);
        setFontColor(new Color(45, 247, 14));
        setTranslucentColors(false);
        setChartStrokeColor(new Color(45, 247, 14));
      }
      break;
    case WHITE:
      {
        setChartColor(Color.white);
        setFontColor(Color.darkGray);
        setTranslucentColors(false);
        setChartStrokeColor(Color.red);
      }
    }

  }

  public LookAndFeel getLookAndFeel() {
    return lookAndFeel;
  }

  public SimpleChart(int initialSize) {
    try {
      init(initialSize);
      thisThread = new Thread(this);
      thisThread.start();
    } catch (Exception e) {
      e.printStackTrace();
    }
  }

  protected void init(int initialSize) {
    for (int i = 0; i < initialSize; i++) {
      data.add(new Integer(0));
    }
    maxYVal = new Integer(0);
    minYVal = new Integer(Integer.MAX_VALUE);
  }

  public void run() {
    while (true) {
      try {
        thisThread.sleep(1000);
      } catch (Exception ex) {
       logger.log(Level.INFO,"Unexpected exception in run() : ", ex);;
      } finally {
      }
    }
  }

  public void setMaxYValue(int maxYValue) {
    this.maxYVal = maxYValue;
    this.maxSetManually = true;
  }

  public void setChartStrokeColor(Color color) {
    if (isTransulcent) {
      this.chartStrokeColor = new Color(color.getRed(), color.getGreen(), color.getBlue(), 125);
    } else {
      this.chartStrokeColor = color;
    }
  }

  public void setTranslucentColors(boolean isTransulcent) {
    this.isTransulcent = isTransulcent;
  }

  protected synchronized void resizeDataArray(int newSize) {
    int currentSize = data.size();
    if (newSize > currentSize) {
      for (int i = 0; i < (newSize - currentSize); i++) {
        data.addFirst(new Integer(0));
      }
    } else {
      for (int i = 0; i < (currentSize - newSize); i++) {
        data.removeLast();
      }
    }
  }

  public void addMeasurement(Integer value) {
    if (!isMaxSetManually()) {
      maxYVal = (maxYVal < value) ? value : maxYVal;
      minYVal = (minYVal > value) ? value : minYVal;
    }
    data.add(value);
    data.removeFirst();
    repaint();
  }

  public void paint(Graphics g) {
    BufferedImage offScreenImage = (BufferedImage)this.createImage(getSize().width, getSize().height);
    Graphics2D offScreenGraphics = offScreenImage.createGraphics();
    double normRatio = (double)this.getSize().height / getMaxYVal();
    if (getData() != null) {

      setChartBackground(offScreenGraphics);
      if (getData().size() != this.getSize().width) {
        resizeDataArray(this.getSize().width / barWidth);
      }
      offScreenGraphics.setColor(getChartStrokeColor());
      offScreenGraphics.setPaintMode();
      drawData(offScreenGraphics, normRatio);
      drawGrid(offScreenGraphics);
      drawTitle(offScreenGraphics);
      drawCurrentValue(offScreenGraphics);
      g.drawImage(offScreenImage, 0, 0, this);
    }
  }

  public void setChartColor(Color color) {
    chartColor = color;
  }

  protected void setChartBackground(Graphics g) {
    g.setColor(chartColor);
    g.fillRect(0, 0, this.getWidth(), this.getHeight());
  }

  protected void drawData(Graphics g, double normRatio) {
    for (int i = 0; i < data.size(); i++) {
      int dataValue = data.get(i);
      int normalizedValue = (int)((double)dataValue * normRatio);
      int renderValue = this.getHeight() - normalizedValue;
      g.drawLine(i, this.getSize().height, i, renderValue);
    }
  }

  protected void drawTitle(Graphics2D g) {
    if (title != null) {
      try {
        Font font = new Font("Arial", Font.BOLD, 11);
        g.setColor(getFontColor());

        FontRenderContext frc = g.getFontRenderContext();
        Rectangle2D bounds = font.getStringBounds(title, frc);
        LineMetrics metrics = font.getLineMetrics(title, frc);
        float width = (float)bounds.getWidth(); // The width of our text
        float lineheight = metrics.getHeight(); // Total line height
        float ascent = metrics.getAscent(); // Top of text to baseline
        float x0 = (float)(getWidth() - width) / 2;
        float y0 = (float)(getHeight() - lineheight) / 2 + ascent;
        g.setFont(font);
        g.drawString(title, x0, y0);
      } catch (NoSuchElementException nse) {
      }
    }
  }

  protected void drawCurrentValue(Graphics2D g) {
    try {

      g.setColor(getFontColor());
      String currentLoad = Integer.toString((Integer)data.getLast());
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

  protected void drawGrid(Graphics2D g) {
    int height = this.getHeight();
    int width = this.getWidth();
    int halfHeight = height / 2;
    int offSetHeight = height - 1;
    int offSetWidth = width - 1;
    g.setColor(gridColor);
    g.drawLine(0, 0, 0, height);
    g.drawLine(offSetWidth, 0, offSetWidth, height);
    g.setStroke(dashedLine);
    g.drawLine(0, 0, offSetWidth, 0);
    g.drawLine(0, offSetHeight, offSetWidth, offSetHeight);
    g.drawLine(0, halfHeight, offSetWidth, halfHeight);
    g.setStroke(solidLine);
  }

  public void update(Graphics g) {
    paint(g);
  }

  public void setFirstRendering(boolean firstRendering) {
    this.firstRendering = firstRendering;
  }

  public boolean isFirstRendering() {
    return firstRendering;
  }

  public void setData(LinkedList data) {
    this.data = data;
  }

  public LinkedList getData() {
    return data;
  }

  protected boolean isMaxSetManually() {
    return maxSetManually;
  }

  protected void setMaxYVal(Integer maxYVal) {
    this.maxYVal = maxYVal;
  }

  public Integer getMaxYVal() {
    return maxYVal;
  }

  public Color getChartStrokeColor() {
    return chartStrokeColor;
  }

  public void setBarWidth(int barWidth) {
    this.barWidth = barWidth;
  }

  public int getBarWidth() {
    return barWidth;
  }

  public void setGridColor(Color gridColor) {
    this.gridColor = gridColor;
  }

  public Color getGridColor() {
    return gridColor;
  }

  public void setDataFont(Font dataFont) {
    this.dataFont = dataFont;
  }

  public Font getDataFont() {
    return dataFont;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  public String getTitle() {
    return title;
  }

  public void setMinYVal(Integer minYVal) {
    this.minYVal = minYVal;
  }

  public Integer getMinYVal() {
    return minYVal;
  }

  public Integer getCurrentYVal() {
    return data.getFirst();
  }

  protected class DataPair {

    int realValue;
    int renderValue;

  }

  public void setFontColor(Color fontColor) {
    this.fontColor = fontColor;
  }

  public Color getFontColor() {
    return fontColor;
  }

  public void setDynamicallyReset(boolean dynamicallyReset) {
    logger.finest("Setting dynamic Max value to : " + dynamicallyReset);
    this.dynamicallyReset = dynamicallyReset;
  }

  public boolean isDynamicallyReset() {
    return dynamicallyReset;
  }

}
