package com.dom.cpumonitor.gui;

//import com.protomatter.syslog.Syslog;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Transparency;
import java.awt.event.ComponentEvent;
import java.awt.event.ComponentListener;
import java.awt.font.FontRenderContext;
import java.awt.font.LineMetrics;
import java.awt.geom.GeneralPath;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;


import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.logging.*;
import java.util.Map;
import java.util.NoSuchElementException;


import javax.swing.JPanel;


public class PrettyChart extends JPanel implements Runnable, ComponentListener {
  
  private static final Logger logger = Logger.getLogger(PrettyChart.class.getName());
  public enum LookAndFeel {

    BLACK,
    WHITE,
    ;

  }
  protected LookAndFeel lookAndFeel = LookAndFeel.WHITE;
  protected LinkedList<Integer> data = new LinkedList<Integer>();
  private Thread thisThread = null;
  protected int width = 0;
  protected int height = 0;

  protected boolean maxSetManually = false;
  protected boolean dynamicallyReset = false;
  protected boolean drawGrid = true;
  protected boolean drawCurrentValue = true;
  protected boolean draw50percentile = true;
  protected boolean drawAdditionalValueLines =true;
  protected Map<String,Integer> additionalValueLines = new HashMap<String,Integer>(2);
  protected Integer maxYVal = new Integer(0);
  protected Integer minYVal = new Integer(Integer.MAX_VALUE);
  protected int itemsToDisplay = 50;
  protected float spacer = 50.0f;
  protected float topBottomborderRatio = 0.001f;
  protected float sidesborderRatio = 0.005f;
  protected float ratio = 1.0f;
  protected float drawingRatio = 1.0f;
  protected int hborder = 10;
  protected int vborder = 10;
  protected int currentValue = 0;
  protected Font dataFont = new Font("Arial", Font.PLAIN, 11);
  protected String title = null;

  protected Color fontColor = Color.black;
  protected Color chartBackgroundColor = Color.white;
  protected Color chartColor = Color.red;
  protected Color gridColor = new Color(146, 146, 146, 125);
  protected Color clrHi = new Color(255, 230, 130);
  protected Color clrLo = new Color(255, 0, 0);
  protected Color chartStrokeColor = Color.red;
  protected BasicStroke solidLine = new BasicStroke(1.0f);
  private final BasicStroke dashedLine = new BasicStroke(1.0f, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER, 10.0f, new float[] { 2.0f, 4.0f }, 0.0f);

  protected void calculateOffsets() {

    width = getSize().width;
    height = getSize().height;
    hborder = (int)((float)this.getSize().width * sidesborderRatio);
    vborder = (int)((float)this.getSize().height * topBottomborderRatio);
    spacer = ((float)(this.getSize().width - (hborder * 2)) / (float)(itemsToDisplay - 1));
    //Syslog.debug(this, "data.size() = " + data.size() + " itemsToDisplay = " + itemsToDisplay + " vborder = " + vborder + " hborder = " + hborder + " height = " + height + " width = " + width + " spacer = " + spacer);

  }

  protected Shape createGraphShape(LinkedList<Integer> graphData) {

    float xLoc = hborder;
    float yEnd = height - vborder;
    GeneralPath gp = new GeneralPath();
    gp.moveTo(xLoc, yEnd);
    float yValue = 0;
    for (int value: graphData) {
      yValue = yEnd - (value * ratio);
      gp.lineTo(xLoc, yValue);
      xLoc += spacer;
    }

    gp.lineTo(xLoc - spacer, yEnd);
    gp.closePath();

    return gp;
  }

  protected void calcRatios() {
    ratio = (float)(height - (vborder * 2)) / ((maxYVal == 0) ? 1 : maxYVal);
    drawingRatio = (float)(height - (vborder * 2)) / 75;
  }

  protected void drawCurrentValue(Graphics2D g) {
    try {
      int fontSize = (11.0f * drawingRatio < 11) ? 11 : (int)(11.0f * drawingRatio);
      dataFont = new Font("Arial", Font.PLAIN, fontSize);
      g.setColor(getFontColor());
      String currentLoad = Integer.toString(currentValue);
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

  private void setColourProfile(Color color) {

    int maxChannel = 0;

    try {
      int r = color.getRed();
      maxChannel = r;
      int g = color.getGreen();
      maxChannel = (g > maxChannel) ? g : maxChannel;
      int b = color.getBlue();
      maxChannel = (b > maxChannel) ? b : maxChannel;
      if (maxChannel == r) {
        clrHi = new Color(setColorRatio(r, 255), setColorRatio(g, 230), setColorRatio(b, 230));
        clrLo = new Color(setColorRatio(r, 100), setColorRatio(g, 10), setColorRatio(b, 10));
      } else if (maxChannel == b) {
        clrHi = new Color(setColorRatio(r, 230), setColorRatio(g, 230), setColorRatio(b, 255));
        clrLo = new Color(setColorRatio(r, 10), setColorRatio(g, 10), setColorRatio(b, 100));
      } else {
        clrHi = new Color(setColorRatio(r, 230), setColorRatio(g, 255), setColorRatio(b, 230));
        clrLo = new Color(setColorRatio(r, 10), setColorRatio(g, 100), setColorRatio(b, 10));
      }

    } catch (Exception e) {
      //Syslog.debug(this,"Exception Setting color profile" + e.getMessage());
    }
  }

  protected void drawGrid(Graphics2D g) {
    int yValue = 0;
    int height = this.getHeight();
    int width = this.getWidth();
    int halfHeight = height / 2;
    int offSetHeight = (height - vborder) - 1;
    int offSetWidth = (width - hborder) + (int)(2 * drawingRatio);
    g.setColor(gridColor);
    g.drawLine(hborder, vborder, hborder, height - vborder);
    g.drawLine(offSetWidth, vborder, offSetWidth, height - vborder);
    g.setStroke(dashedLine);
    g.drawLine(hborder, 0 + vborder, offSetWidth, 0 + vborder);
    g.drawLine(hborder, offSetHeight, offSetWidth, offSetHeight);
    if (draw50percentile) {
      g.drawLine(hborder, halfHeight, offSetWidth, halfHeight);
    }
    float yEnd = height - vborder;
    
    if (drawAdditionalValueLines) {
      for (Map.Entry e : additionalValueLines.entrySet()) {
        yValue = (int)(yEnd - ((Integer)e.getValue() * ratio));
        g.drawLine(hborder, yValue, offSetWidth, yValue);
        drawLineText(g,(String)e.getKey(),yValue);
      }
    }
    g.setStroke(solidLine);
  }
  
  protected void drawLineText(Graphics2D g, String text, int yValue) {
    try {
      int fontSize = (6.0f * drawingRatio < 6) ? 6 : (int)(6.0f * drawingRatio);
      dataFont = new Font("Arial", Font.PLAIN, fontSize);
      g.setColor(gridColor);
      
      //FontRenderContext frc = g.getFontRenderContext();
      //Rectangle2D bounds = dataFont.getStringBounds(text, frc);
      //LineMetrics metrics = dataFont.getLineMetrics(text, frc);
      //float width = (float)bounds.getWidth(); // The width of our text
      //float lineheight = metrics.getHeight(); // Total line height
      //float ascent = metrics.getAscent(); // Top of text to baseline
      float x0 = 5;
      float y0 = yValue - 4; // - ascent;
      g.setFont(dataFont);
      g.drawString(text, x0, y0);
    } catch (NoSuchElementException nse) {
    }
  }

  private int setColorRatio(int value, int diff) {
    return maxrgb((int)(((float)diff / 255.0f) * value));
  }

  private int maxrgb(int rgb) {
    rgb = (rgb > 255) ? 255 : rgb;
    return rgb;
  }

  protected void init(int initialSize) {
    itemsToDisplay = initialSize;
    for (int i = 0; i < itemsToDisplay; i++) {
      data.add(new Integer(0));
    }
    maxYVal = new Integer(0);
    minYVal = new Integer(Integer.MAX_VALUE);
  }

  //  public void setMaxYValue(int maxYValue) {
  //    this.maxYVal = maxYValue;
  //    this.maxSetManually = true;
  //  }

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

  public void addMeasurement(Integer value) throws Exception {
    //Syslog.debug(this,"Value added : " + value);
    if (!isMaxSetManually()) {
      maxYVal = (maxYVal < value) ? value : maxYVal;
      //minYVal = (minYVal > value) ? value : minYVal;
    }
    maxYVal = (maxYVal < minYVal) ? minYVal : maxYVal;
    currentValue = value;
    data.add(value);
    data.removeFirst();
    calcRatios();
    repaint();
  }

  private BufferedImage createClipImage(Shape s, Graphics2D g) {
    GraphicsConfiguration gc = g.getDeviceConfiguration();
    BufferedImage img = gc.createCompatibleImage(width, height, Transparency.TRANSLUCENT);
    Graphics2D g2 = img.createGraphics();
    g2.setComposite(AlphaComposite.Clear);
    g2.fillRect(0, 0, width, height);
    g2.setComposite(AlphaComposite.Src);
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    g2.setColor(Color.WHITE);
    g2.fill(s);
    g2.dispose();

    return img;
  }

  private static Color getMixedColor(Color c1, float pct1, Color c2, float pct2) {
    float[] clr1 = c1.getComponents(null);
    float[] clr2 = c2.getComponents(null);
    for (int i = 0; i < clr1.length; i++) {
      clr1[i] = (clr1[i] * pct1) + (clr2[i] * pct2);
    }
    return new Color(clr1[0], clr1[1], clr1[2], clr1[3]);
  }

  public PrettyChart(Color baseColor) {
    this.addComponentListener(this);
    calculateOffsets();
    chartColor = baseColor;
    thisThread = new Thread(this);
    thisThread.start();
  }

  public PrettyChart() {
    logger.finest("Creating Pretty Chart V1.0");
    this.addComponentListener(this);
    calculateOffsets();
    thisThread = new Thread(this);
    thisThread.start();
  }

  public void run() {

    try {
      while (true) {
        thisThread.sleep(1000);
      }
    } catch (Exception ex) {
      logger.log(Level.INFO,"Exception on PrettyChart() thread ", ex);
    } finally {
    }

  }

  public BufferedImage colourGraph(Graphics g, Shape shape, Color color) {
    setColourProfile(color);
    BufferedImage graphImage = createClipImage(shape, (Graphics2D)g);
    Graphics2D g2 = graphImage.createGraphics();
    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
    BasicStroke stroke = new BasicStroke(2.0f * drawingRatio);
    g2.setColor(clrHi);
    g2.setStroke(stroke);
    g2.draw(shape);
    g2.setPaint(new GradientPaint(0, 0, clrHi, 0, height, clrLo));
    g2.fill(shape);
    g2.dispose();
    return graphImage;
  }

  public void paint(Graphics g) {

    try {
      if (width > 0 && height > 0) {
        ((Graphics2D)g).setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Shape graphShape = createGraphShape(data);

        g.setColor(chartBackgroundColor);
        g.fillRect(0, 0, width, height);

        BufferedImage graphImage = colourGraph(g, graphShape, chartColor);

        g.drawImage(graphImage, 0, 0, null);
        drawGrid((Graphics2D)g);
        if (isDrawCurrentValue()) {
          drawCurrentValue((Graphics2D)g);
        }
      }
    } catch (Exception e) {
      //Syslog.debug(this,"Unexpected Exception in paint() : ",e);
       logger.log(Level.INFO,"Unexpected Exception in paint() : ",e);
    }
  }

  public void setLookandFeel(LookAndFeel lookAndFeel) {
    this.lookAndFeel = lookAndFeel;
    switch (lookAndFeel) {
    case BLACK:
      {
        setChartColor(Color.red);
        setChartBackgroundColor(Color.black);
        setFontColor(new Color(45, 247, 14));
        setChartStrokeColor(new Color(45, 247, 14));
      }
      break;
    case WHITE:
      {
        setChartColor(Color.red);
        setChartBackgroundColor(Color.white);
        setFontColor(Color.darkGray);
        setChartStrokeColor(Color.red);
      }
    }

  }

  public void componentResized(ComponentEvent componentEvent) {
    logger.finest("Resize Occured : Calculating borders etc.");
    calculateOffsets();
  }

  public void componentMoved(ComponentEvent componentEvent) {
  }

  public void componentShown(ComponentEvent componentEvent) {
  }

  public void componentHidden(ComponentEvent componentEvent) {
  }

  public void setChartStrokeColor(Color color) {
    this.chartStrokeColor = color;
  }

  public void setMaxYValue(int maxYValue) {
    this.maxYVal = maxYValue;
    this.maxSetManually = true;
  }

  public Color getChartStrokeColor() {
    return chartStrokeColor;
  }

  public void setFontColor(Color fontColor) {
    this.fontColor = fontColor;
  }

  public Color getFontColor() {
    return fontColor;
  }

  public void setMaxSetManually(boolean maxSetManually) {
    this.maxSetManually = maxSetManually;
  }

  public boolean isMaxSetManually() {
    return maxSetManually;
  }

  public void setItemsToDisplay(int itemsToDisplay) {
    this.itemsToDisplay = itemsToDisplay;
  }

  public int getItemsToDisplay() {
    return itemsToDisplay;
  }

  public void setMinYVal(Integer minYVal) {
    this.minYVal = minYVal;
    maxYVal = (maxYVal < minYVal) ? minYVal : maxYVal;
    //Syslog.debug(this,"Minimum Y value is set to : " + minYVal + " . Max value is set to " + maxYVal);
  }

  public Integer getMinYVal() {
    return minYVal;
  }

  protected void setMaxYVal(Integer maxYVal) {
    this.maxYVal = maxYVal;
  }

  public Integer getMaxYVal() {
    return maxYVal;
  }

  public void setDrawGrid(boolean drawGrid) {
    this.drawGrid = drawGrid;
  }

  public boolean isDrawGrid() {
    return drawGrid;
  }

  public void setDynamicallyReset(boolean dynamicallyReset) {
    logger.finest("Dynamically resizing chart set to " + dynamicallyReset);
    this.dynamicallyReset = dynamicallyReset;
  }

  public boolean isDynamicallyReset() {
    return dynamicallyReset;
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

  public void setChartColor(Color chartColor) {
    this.chartColor = chartColor;
  }

  public Color getChartColor() {
    return chartColor;
  }

  public void setDrawCurrentValue(boolean drawCurrentValue) {
    this.drawCurrentValue = drawCurrentValue;
  }

  public boolean isDrawCurrentValue() {
    return drawCurrentValue;
  }

  public void setData(LinkedList<Integer> data) {
    this.data = data;
  }

  public LinkedList<Integer> getData() {
    return data;
  }

  public void setChartBackgroundColor(Color chartBackgroundColor) {
    this.chartBackgroundColor = chartBackgroundColor;
  }

  public Color getChartBackgroundColor() {
    return chartBackgroundColor;
  }
  
  public void setAdditionalValueLines(Map<String,Integer> additionalValueLines) {
    this.additionalValueLines = additionalValueLines;
    this.drawAdditionalValueLines = true;
  }

  public void setDrawAdditionalValueLines(boolean drawAdditionalValueLines) {
    this.drawAdditionalValueLines = drawAdditionalValueLines;
  }
  
  public void setDraw50percentile(boolean draw50percentile) {
    this.draw50percentile = draw50percentile;
  }

}

