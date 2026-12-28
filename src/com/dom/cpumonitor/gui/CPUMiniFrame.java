package com.dom.cpumonitor.gui;

import com.dom.cpumonitor.CPUMonitorConfigFactory;
import com.dom.cpumonitor.ConnectionListener;
import com.dom.cpumonitor.LoadInfo;
import com.dom.cpumonitor.MonitoredServerFactory;
import com.dom.cpumonitor.Preference;
import com.dom.cpumonitor.PreferenceListener;
import com.dom.cpumonitor.jaxb.CPUMonitor;
import com.dom.cpumonitor.jaxb.MonitoredNode;
import com.dom.cpumonitor.osmonitor.MonitoredServer;
import com.dom.cpumonitor.utilities.ExtensionFilter;


import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;


import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;


import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;


import java.text.DateFormat;
import java.text.DecimalFormat;
import java.text.NumberFormat;


import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedList;
import java.util.List;
import java.util.logging.*;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import javax.swing.SwingConstants;
import javax.swing.border.EtchedBorder;
import javax.swing.table.AbstractTableModel;


public class CPUMiniFrame extends JFrame implements Runnable, PreferenceListener {

  private static final Logger logger = Logger.getLogger(CPUMiniFrame.class.getName());
  private JScrollPane tableScrollPanel = new JScrollPane();
  private JTable monitorTable = new JTable();
  private AbstractTableModel monitorAbstractTable = null;
  private CPUMonitor cpuMonitor = null;
  private String[] columns = { "Column1" };
  private List<JPanel> chartList = new LinkedList<JPanel>();
  private List<ConnectionListener> connectionListeners = new ArrayList<ConnectionListener>();
  private Thread thisThread = null;
  //private JToolBar jToolBar1 = new JToolBar();
  private JToggleButton recordButton = new JToggleButton();
  private JButton preferencesButton = new JButton();
  private ImageIcon imageRecord = new ImageIcon();
  private ImageIcon imagePreferences = new ImageIcon();
  private ImageIcon imageBigRecord = new ImageIcon();
  private StatsDetail diskReadDetail = new StatsDetail();
  private StatsDetail diskWriteDetail = new StatsDetail();
  private StatsDetail averageCPUUserDetail = new StatsDetail();
  private StatsDetail averageCPUSystemDetail = new StatsDetail();
  private StatsDetail averageCPUWaitDetail = new StatsDetail();
  private JPanel ioHolderPanel = new JPanel();
  private JPanel cpuHolderPanel = new JPanel();
  private FormLayout cpuLayout = new FormLayout("f:3dlu:n, f:max(d;20dlu):n, f:3dlu:n, f:max(d;20dlu):g", "c:p:n");
  private FormLayout buttonLayout = new FormLayout("f:p:n, f:3dlu:n, f:p:n, f:3dlu:n", "c:p:n");
  private FormLayout ioLayout = new FormLayout("f:max(d;20dlu):n, f:max(d;20dlu):n, f:max(d;20dlu):n", "c:p:n");
  private FormLayout formLayout1 = new FormLayout("f:3dlu:n, f:100px:n, f:max(d;20dlu):g, f:max(d;20dlu):g", "c:p:n");
  private FormLayout overviewFormLayout = new FormLayout("f:3dlu:n, f:100px:n, f:max(d;20dlu):g, f:max(d;20dlu):g", "c:p:n,c:1dlu:n");
  private FormLayout mainFormLayout = new FormLayout("f:max(d;20dlu):g", "c:p:n, c:p:n, c:p:n, c:max(d;15dlu):g");
  
  private Preference preferences = new Preference();
  private PrintWriter outputFileWriter = null;
  private final String OUTPUTFILE = "cpu";
  private final NumberFormat nf = new DecimalFormat("###,##0.0");
  private JPanel overviewPanel = new JPanel();

  private JLabel hostnameLabel = new JLabel();
  private JPanel labelPanel = new JPanel();

  private JLabel cpuLabel = new JLabel();
  private JLabel jLabel3 = new JLabel();
  private PrettyChart.LookAndFeel lookAndFeel = PrettyChart.LookAndFeel.WHITE;
  private JPanel buttonPanel = new JPanel();


  public CPUMiniFrame(CPUMonitor cpuMonitor, ConnectionListener cl) {
    connectionListeners.add(cl);
    this.cpuMonitor = cpuMonitor;
    try {
      jbInit();

      setLookAndFeel(PrettyChart.LookAndFeel.BLACK);
      initSources();
      initTable();
      preferences.addPreferenceListener(this);
      thisThread = new Thread(this, "CPUMonitorFrame");
      //this.pack();
      thisThread.start();
    } catch (Exception e) {
      logger.log(Level.INFO,"Unexpected error in CPUMonitorFrame()", e);
    }
  }

  private void this_windowClosing(WindowEvent e) {
    logger.finest("Closing the window");
    if (outputFileWriter != null) {
      outputFileWriter.close();
      outputFileWriter = null;
    }
  }

  public void addConnectionListener(ConnectionListener cl) {
    connectionListeners.add(cl);
  }

  private void fireConnectionEvent(int percentageConnected) {
    for (ConnectionListener cl : connectionListeners) {
      cl.connectionEventOccured(percentageConnected);
    }
  }

  private void fireConnectingToHostEvent(String hostname) {
    for (ConnectionListener cl : connectionListeners) {
      cl.connectingToEventOccured(hostname);
    }
  }

  public void run() {
    while (true) {
      try {
        monitorAbstractTable.fireTableDataChanged();
        if (recordButton.isSelected()) {
          if (outputFileWriter != null) {
            outputFileWriter.print(DateFormat.getTimeInstance().format(new Date(System.currentTimeMillis())));
            for (JPanel chart : chartList) {
              if (chart instanceof MiniOverviewChart) {
                LoadInfo li = ((MiniOverviewChart)chart).getMonitoredServer().getLastReading();
                outputFileWriter.print("\t" + li.getUsr() + "\t" + li.getSys() + "\t" + li.getWait() + "\t" + li.getBi() + "\t" + li.getBo());
              }
            }
            outputFileWriter.println();
          }
        }
        summariseMetrics();
        thisThread.sleep(preferences.getRefreshRate());
      } catch (Exception ex) {
        logger.log(Level.INFO,"Unexpected error in CPUMonitorFrame()", ex);
      }
    }
  }

  private void preferencesButtonActionPerformed(ActionEvent e) {
    PreferencesFrame pf = new PreferencesFrame(preferences);
    pf.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    centerAndShow(pf);
  }

  public void preferenceChanged() {
    for (JPanel chart : chartList) {
      if (chart instanceof MiniOverviewChart) {
        ((MiniOverviewChart)chart).setRefreshRate(preferences.getRefreshRate());
        ((MiniOverviewChart)chart).setDynamicallyReset(preferences.isDynamicallyReset());
      }
    }

  }

  public static void centerAndShow(Window aWindow) {
    //aWindow.pack();
    Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
    Dimension window = aWindow.getSize();
    if (window.height > screen.height) {
      window.height = screen.height;
    }
    if (window.width > screen.width) {
      window.width = screen.width;
    }
    int xCoord = (screen.width / 2 - window.width / 2);
    int yCoord = (screen.height / 2 - window.height / 2);
    aWindow.setLocation(xCoord, yCoord);
    aWindow.setVisible(true);
  }

  private void summariseMetrics() throws Exception {

    float usr = 0;
    float sys = 0;
    float wai = 0;
    float dr = 0;
    float dw = 0;

    for (JPanel chart : chartList) {
      if (chart instanceof MiniOverviewChart) {
        LoadInfo loadinfo = ((MiniOverviewChart)chart).getLoadInfo();
        usr += loadinfo.getUsr();
        sys += loadinfo.getSys();
        wai += loadinfo.getWait();
        dr += loadinfo.getBo();
        dw += loadinfo.getBi();
        ((MiniOverviewChart)chart).setLabels(); // bit of a hack and the wrong place but forces charts to be show with latest info.
      }
    }
    averageCPUUserDetail.setValue((int)(usr / chartList.size()) + "%");
    averageCPUSystemDetail.setValue((int)(sys / chartList.size()) + "%");
    averageCPUWaitDetail.setValue((int)(wai / chartList.size()) + "%");
    diskReadDetail.setValue(nf.format(dw / 1024F) + " MB/s");
    diskWriteDetail.setValue(nf.format(dr / 1024F) + " MB/s");

  }

  private void initSources() {
    logger.finest("initSources()");
    int numberOfServers = cpuMonitor.getMonitoredNode().size();
    int serversConnected = 0;
    for (MonitoredNode monitioredNode : cpuMonitor.getMonitoredNode()) {
      try {
        fireConnectingToHostEvent(monitioredNode.getHostName());
        logger.finest("Getting new MonitoredServer for server : " + monitioredNode.getHostName() + " , username : " + monitioredNode.getUsername());
        System.out.println("Getting new MonitoredServer for server : " + monitioredNode.getHostName() + " , username : " + monitioredNode.getUsername() + " , password : " + monitioredNode.getPassword() + ", port : " + monitioredNode.getPort());
        boolean sucessfulConnection = false;
        String errorMessage = "Unknown reason";
        MonitoredServer ms = null;
        try {
          ms = MonitoredServerFactory.getMonitoredServer(monitioredNode.getUsername(), monitioredNode.getPassword(), monitioredNode.getHostName(), monitioredNode.getPort());
          sucessfulConnection = true;
        } catch (Exception e) {
          sucessfulConnection = false;
          errorMessage = e.getMessage();
          logger.log(Level.INFO,"Failed to connect to server " + monitioredNode.getHostName() + " : " + e.getMessage());
        }
        int percentageComplete = (int)(((double)++serversConnected / (double)numberOfServers) * 100D);
        if (sucessfulConnection) {
          fireConnectionEvent(percentageComplete);
         logger.finest("Got MonitoredServer : " + ms.getHostname());
          ms.setComment(monitioredNode.getComment());
          MiniOverviewChart ovc = new MiniOverviewChart(ms);
          //        ovc.setCommentLabel(ms.getComment());
          ovc.setLabels();
          ovc.setLookAndFeel(PrettyChart.LookAndFeel.BLACK);
          chartList.add(ovc);
        } else {
          SimpleErrorPanel ep = new SimpleErrorPanel( monitioredNode.getHostName(), "Unable to connect to server : " + errorMessage);
          ep.setLookAndFeel(PrettyChart.LookAndFeel.BLACK);
          chartList.add(ep);
        }
      } catch (Exception e) {
        logger.log(Level.INFO,"Connection issue to node " + monitioredNode.getHostName(), e);
        break;
      }
    }
  }

  private void initTable() {
    logger.finest("initTable()");
    logger.finest("Expecting " + chartList.size() + " nodes to monitor");
    monitorAbstractTable = new AbstractTableModel() {

        public int getRowCount() {
          int result = 0;
          if (cpuMonitor != null) {
            //result = cpuMonitor.getMonitoredNode().size();
            result = chartList.size();
          }
          return result;
        }

        public int getColumnCount() {
          return 1;
        }

        public Object getValueAt(int row, int column) {
          JPanel result = null;
          if ((cpuMonitor != null) && (chartList.size() != 0)) {
            result = (JPanel)chartList.get(row);
          }
          return result;
        }

        public String getColumnName(int column) {
          return columns[column];
        }

        public boolean isCellEditable(int row, int column) {
          return false;
        }

        public Class getColumnClass(int column) {

          return JPanel.class;
        }

      };

    monitorTable.setModel(monitorAbstractTable);
    monitorTable.getColumnModel().getColumn(0).setCellRenderer(new MiniOverviewChart());
    monitorTable.setRowHeight(30);
    //monitorTable.setBackground(Color.black);
    //tableScrollPanel.setBackground(Color.black);

    monitorTable.getTableHeader().setVisible(false);
    monitorTable.getTableHeader().setPreferredSize(new Dimension(3220000, 0));
    monitorTable.setShowHorizontalLines(false);
    monitorTable.setShowVerticalLines(false);

  }

  private void jbInit() throws Exception {
    ClassLoader classloader = this.getClass().getClassLoader();
    imageRecord = new ImageIcon(classloader.getResource("images/record3.png"));
    imagePreferences = new ImageIcon(classloader.getResource("images/preferences3.png"));
    imageBigRecord = new ImageIcon(classloader.getResource("images/bigrecord.png"));
    this.getContentPane().setLayout(mainFormLayout);
    this.setSize(new Dimension(600, 200));
    this.addWindowListener(new WindowAdapter() {

        public void windowClosing(WindowEvent e) {
          this_windowClosing(e);
        }

      });
    tableScrollPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
    monitorTable.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
    //jToolBar1.setFloatable(false);
    recordButton.setIcon(imageRecord);
    recordButton.setBorderPainted(false);
    recordButton.setToolTipText("Record Load : Press to start recording load info to a file");
    recordButton.setPreferredSize(new Dimension(16, 16));
    recordButton.addActionListener(new ActionListener() {

        public void actionPerformed(ActionEvent e) {
          recordButtonActionPerformed(e);
        }

      });
    preferencesButton.setIcon(imagePreferences);
    preferencesButton.setBorderPainted(false);
    preferencesButton.setToolTipText("Preferences : Press to change settings  ");
    preferencesButton.setPreferredSize(new Dimension(16, 16));
    preferencesButton.addActionListener(new ActionListener() {

        public void actionPerformed(ActionEvent e) {
          preferencesButtonActionPerformed(e);
        }

      });
    //jToolBar1.setPreferredSize(new Dimension(523, 22));

    diskReadDetail.setkeyColor(new Color(254, 231, 114, 175));
    diskReadDetail.setDescription("Read");
    diskReadDetail.setValue("0 MB/s");

    diskWriteDetail.setkeyColor(new Color(89, 131, 181, 175));
    diskWriteDetail.setDescription("Write");
    diskWriteDetail.setValue("0 MB/s");

    averageCPUUserDetail.setkeyColor(new Color(0, 255, 0, 255));
    averageCPUUserDetail.setDescription("User");
    averageCPUUserDetail.setValue("0%");
    averageCPUSystemDetail.setkeyColor(new Color(255, 0, 0, 255));
    averageCPUSystemDetail.setDescription("Sys");
    averageCPUSystemDetail.setValue("0%");
    averageCPUWaitDetail.setkeyColor(new Color(0, 0, 255, 255));
    averageCPUWaitDetail.setDescription("Wait");
    averageCPUWaitDetail.setValue("0%");

    ioHolderPanel.setLayout(cpuLayout);
    ioHolderPanel.setPreferredSize(new Dimension(200, 12));
    cpuHolderPanel.setLayout(ioLayout);
    cpuHolderPanel.setPreferredSize(new Dimension(200, 12));
    cpuHolderPanel.add(averageCPUUserDetail, new CellConstraints(1, 1, 1, 1, CellConstraints.FILL, CellConstraints.CENTER));
    cpuHolderPanel.add(averageCPUSystemDetail, new CellConstraints(2, 1, 1, 1, CellConstraints.FILL, CellConstraints.CENTER));
    cpuHolderPanel.add(averageCPUWaitDetail, new CellConstraints(3, 1, 1, 1, CellConstraints.FILL, CellConstraints.CENTER));
    ioHolderPanel.add(diskReadDetail, new CellConstraints(2, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    ioHolderPanel.add(diskWriteDetail, new CellConstraints(4, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));

    overviewPanel.setPreferredSize(new Dimension(523, 14));
    overviewPanel.setLayout(overviewFormLayout);
    overviewPanel.add(cpuHolderPanel, new CellConstraints(3, 1, 1, 1, CellConstraints.CENTER, CellConstraints.CENTER));
    overviewPanel.add(ioHolderPanel, new CellConstraints(4, 1, 1, 1, CellConstraints.CENTER, CellConstraints.CENTER));
    //overviewPanel.add(hostnameLabel, new CellConstraints(2, 1, 1, 1, CellConstraints.FILL, CellConstraints.BOTTOM));
    overviewPanel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
    hostnameLabel.setText("Hostname");
    hostnameLabel.setFont(new Font("Lucida Sans", 1, 9));
    hostnameLabel.setPreferredSize(new Dimension(200, 12));
    labelPanel.setLayout(formLayout1);
    cpuLabel.setText("CPU");
    cpuLabel.setHorizontalAlignment(SwingConstants.CENTER);
    cpuLabel.setMinimumSize(new Dimension(200, 16));
    cpuLabel.setPreferredSize(new Dimension(200, 12));
    cpuLabel.setFont(new Font("Lucida Sans", 1, 9));
    jLabel3.setText("I/O");
    jLabel3.setHorizontalAlignment(SwingConstants.CENTER);
    jLabel3.setPreferredSize(new Dimension(200, 12));
    jLabel3.setFont(new Font("Lucida Sans", 1, 9));
    buttonPanel.setLayout(buttonLayout);
    labelPanel.add(cpuLabel, new CellConstraints(3, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    labelPanel.add(jLabel3, new CellConstraints(4, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    buttonPanel.add(recordButton, new CellConstraints(1, 1, 1, 1, CellConstraints.CENTER, CellConstraints.CENTER));
    buttonPanel.add(preferencesButton, new CellConstraints(3, 1, 1, 1, CellConstraints.DEFAULT, CellConstraints.DEFAULT));
    labelPanel.add(buttonPanel, new CellConstraints(2, 1, 1, 1, CellConstraints.LEFT, CellConstraints.CENTER));
    this.getContentPane().add(labelPanel, new CellConstraints(1, 2, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
    tableScrollPanel.getViewport().add(monitorTable, null);
    this.getContentPane().add(tableScrollPanel, new CellConstraints(1, 4, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
    //this.getContentPane().add(jToolBar1, new CellConstraints(1, 1, 1, 1, CellConstraints.FILL, CellConstraints.FILL));
    this.getContentPane().add(overviewPanel, new CellConstraints(1, 3, 1, 1, CellConstraints.FILL, CellConstraints.FILL));

  }

  public void setLookAndFeel(PrettyChart.LookAndFeel lookAndFeel) {

    this.lookAndFeel = lookAndFeel;
    switch (lookAndFeel) {
    case WHITE:
      {
        this.setBackground(Color.white);
        overviewPanel.setBackground(Color.white);
        setPanelFontAndColor(labelPanel, new Font("Arial", 1, 9), Color.black, Color.white);
        setPanelFontAndColor(averageCPUSystemDetail, new Font("Arial", 1, 9), Color.black, Color.white);
        setPanelFontAndColor(averageCPUUserDetail, new Font("Arial", 1, 9), Color.black, Color.white);
        setPanelFontAndColor(averageCPUWaitDetail, new Font("Arial", 1, 9), Color.black, Color.white);
        setPanelFontAndColor(diskReadDetail, new Font("Arial", 1, 9), Color.black, Color.white);
        setPanelFontAndColor(diskWriteDetail, new Font("Arial", 1, 9), Color.black, Color.white);
        setPanelFontAndColor(buttonPanel, new Font("Arial", 1, 9), Color.black, Color.white);
        setPanelFontAndColor(overviewPanel, new Font("Arial", 1, 9), Color.black, Color.white);

      }
      break;
    case BLACK:
      {
        this.setBackground(Color.black);
        tableScrollPanel.setBackground(Color.black);
        monitorTable.setBackground(Color.black);
        recordButton.setBackground(Color.black);
        preferencesButton.setBackground(Color.black);
        setPanelFontAndColor(buttonPanel, new Font("Arial", 1, 9), new Color(45, 247, 14), Color.black);
        setPanelFontAndColor(overviewPanel, new Font("Arial", 1, 9), new Color(45, 247, 14), Color.black);
        setPanelFontAndColor(averageCPUSystemDetail, new Font("Arial", 1, 9), new Color(45, 247, 14),Color.black);
        setPanelFontAndColor(averageCPUUserDetail, new Font("Arial", 1, 9), new Color(45, 247, 14),Color.black);
        setPanelFontAndColor(averageCPUWaitDetail, new Font("Arial", 1, 9), new Color(45, 247, 14),Color.black);
        setPanelFontAndColor(diskReadDetail, new Font("Arial", 1, 9), new Color(45, 247, 14),Color.black);
        setPanelFontAndColor(diskWriteDetail, new Font("Arial", 1, 9), new Color(45, 247, 14),Color.black);
        setPanelFontAndColor(labelPanel, new Font("Arial", 1, 9), new Color(45, 247, 14),Color.black);
        setPanelFontAndColor(ioHolderPanel, new Font("Arial", 1, 9), new Color(45, 247, 14),Color.black);
        setPanelFontAndColor(cpuHolderPanel, new Font("Arial", 1, 9), new Color(45, 247, 14),Color.black);
      }
      break;
    }
  }
  
  private void setPanelFontAndColor(JPanel panel, Font font, Color fcolor, Color bcolor) {
    logger.finest("setPanelFontAndColor(JPanel panel, Font font, Color color) : " + fcolor.toString());
    panel.setOpaque(true);
    panel.setBackground(bcolor);
    for (Component component : panel.getComponents()) {
      if (component instanceof JLabel) {
        component.setForeground(fcolor);
        component.setFont(font);
      }
    }
  }

  private void openTableButtonActionPerformed(ActionEvent e) {
    try {
      JFileChooser jfilechooser = new JFileChooser();
      jfilechooser.setCurrentDirectory(new File("."));
      jfilechooser.setFileFilter(new ExtensionFilter("xml"));
      jfilechooser.showOpenDialog(this);
      File file = jfilechooser.getSelectedFile();
      try {
        CPUMonitor newCpuMonitor = CPUMonitorConfigFactory.getCPUMonitorFactory(file);
        this.cpuMonitor = newCpuMonitor;
        initSources();
        initTable();
      } catch (Exception exception1) {
        JOptionPane.showMessageDialog(this, "Unable to use selected configuration file, please check its syntax and try again", "Error with Selected File", 0);
        logger.log(Level.INFO,"Error in MainFrame init : ", exception1);
      }
    } catch (Exception exception) {
      JOptionPane.showMessageDialog(this, "Unable to use selected configuration file, please check its syntax and try again", "Error with Selected File", 0);
      logger.info("Unable to open selected File");
    } finally {
    }
  }

  private void recordButtonActionPerformed(ActionEvent e) {
    try {
      if (recordButton.isSelected()) {
        String fileName = OUTPUTFILE + DateFormat.getDateTimeInstance().format(new Date(System.currentTimeMillis()));
        fileName = fileName.replaceAll("[\\W]", "");
        File monitorFile = new File(fileName + ".txt");

        logger.finest("Creating output file " + fileName + ".txt");
        outputFileWriter = new PrintWriter(new BufferedWriter(new FileWriter(monitorFile)));
        for (JPanel chart : chartList) {
          if (chart instanceof MiniOverviewChart) {
            outputFileWriter.print(((MiniOverviewChart)chart).getMonitoredServer().getHostname() + "\t");
          }
        }
        outputFileWriter.println();
        outputFileWriter.print("Time\t");
        for (JPanel chart : chartList) {
          if (chart instanceof MiniOverviewChart) {
          outputFileWriter.print("\tUsr\tSys\tWait\tBi\tBo");
          }
        }
        outputFileWriter.println();
        JOptionPane.showMessageDialog(this, "Recording data into file " + fileName + ".txt.\nPressing the record button again will halt the recording", "Recording", JOptionPane.INFORMATION_MESSAGE,
                                      imageBigRecord);

      } else {
        if (outputFileWriter != null) {
          outputFileWriter.close();
          outputFileWriter = null;
        }
        JOptionPane.showMessageDialog(this, "Stopping recording", "Recording", JOptionPane.INFORMATION_MESSAGE, imageBigRecord);
      }
    } catch (IOException ex) {
      logger.log(Level.INFO,"Unable to write to results file");
    }
  }

}
