package brown.gui;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;
import javax.swing.*;

import brown.core.Report;
import brown.gui.Dialogs.CustomFileFilter;
import brown.gui.Dialogs.ErrorDialog;
import brown.gui.Dialogs.SaveImageDialog;
import brown.util.ExcelExporter;
import brown.util.Keyfile;
import brown.util.ReportPrinter;

public class MainGUI extends JFrame {
	private static final long serialVersionUID = 1L;

	private Report report = new Report();
	
	private final ReportPrinter REPORT_PRINTER = new ReportPrinter(this);
	
	private final Object monitor = new Object();
	private boolean refreshScheduled = false;

	private SidePanel sidePanel;
	private ReportVisualizer visualizer;
	
	private SaveImageDialog saveImageDialog = new SaveImageDialog();
	
	private File curFile = null;
	private boolean modified = false;
	
	public MainGUI() {
		System.setProperty("sun.java2d.opengl","True");
		
		this.setTitle("LVAM Report Generator");
		setupScreen();
		createMenuBar();
		
		visualizer = new ReportVisualizer(this);
		sidePanel = new SidePanel(this);
		
		JSplitPane split = new JSplitPane ( JSplitPane.HORIZONTAL_SPLIT, visualizer, sidePanel );
		split.setDividerLocation(this.getWidth() - 490);
		split.setResizeWeight( 0.8 );
		this.add(split);
		
		startRefreshLoop();
		
		visualizer.addComponentListener(new ComponentAdapter() {
			@Override
			public void componentResized(ComponentEvent e) {
				scheduleRefresh();
				
			}
		});
		
		this.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
		
		this.addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				if ( promptSave() ) {
					MainGUI.this.dispose();
					System.exit(0);
				}
			}
		});
	}
	
	public void scheduleRefresh() {
		synchronized ( monitor ) {
			refreshScheduled = true;
			monitor.notifyAll();
		}
	}
	
	public void markDirty() {
		modified = true;
	}
	
	private void startRefreshLoop() {
		new Thread(new Runnable() {
			public void run() {
				while ( true ) {
					while ( true ) {
						synchronized ( monitor ) {
							if ( refreshScheduled )
								break;
							try {
								monitor.wait();
							} catch (InterruptedException e) {
								e.printStackTrace();
							}
						}
					}
					
					while ( true ) {
						synchronized ( monitor ) {
							refreshScheduled = false;
							try {
								monitor.wait(300);
							} catch (InterruptedException e) {
								e.printStackTrace();
							}
							if ( !refreshScheduled ) {
								try {
									visualizer.regen();
									visualizer.repaint();	
								} catch (Exception e) {
									new ErrorDialog(e).show(MainGUI.this);
								}
								
								break;
							}
						}
						
					}
				}
			}
		}).start();
	}
	
	public Report getReport() {
		return report;
	}
	
	private void createMenuBar() {
		JMenuBar menuBar = new JMenuBar();
		JMenuItem itm;
		
		JMenu file = new JMenu("File");
		file.setMnemonic(KeyEvent.VK_F);
		menuBar.add(file);
		
		file.add(itm = new JMenuItem("New Report"));
		itm.setMnemonic(KeyEvent.VK_N);
		itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_N, ActionEvent.CTRL_MASK));
		itm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ae) {
				if ( promptSave() ) {
					curFile = null;
					modified = false;
					report = new Report();
					sidePanel.updateMonitors();
					sidePanel.reloadColList();
					scheduleRefresh();
				}
			}
		});
		
		file.add(itm = new JMenuItem("Open Report"));
		itm.setMnemonic(KeyEvent.VK_O);
		itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, ActionEvent.CTRL_MASK));
		itm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ae) {
				if ( promptSave() ) {
					JFileChooser jfc = new JFileChooser();
					
					if ( curFile != null )
						jfc.setSelectedFile(curFile);
					else if ( saveImageDialog.getCurrentDirectory() != null )
						jfc.setCurrentDirectory( saveImageDialog.getCurrentDirectory() );
					
					jfc.setAcceptAllFileFilterUsed(false);
					jfc.setFileFilter(new CustomFileFilter("LVAM Reports", "lvam"));
					
					if ( jfc.showOpenDialog(MainGUI.this) == JFileChooser.APPROVE_OPTION ) {
						File f = jfc.getSelectedFile();
						
						if ( !jfc.getFileFilter().accept(f) ) {
							if ( CustomFileFilter.getExtension(f) == null ) {
								f = new File(f.getAbsolutePath() + ".lvam");
							}
						}
						
						if ( !f.exists() ) {
							JOptionPane.showMessageDialog(MainGUI.this, "File '" + f.getName() + "' does not exist.");
							return;
						}
						
						curFile = f;
						modified = false;
						
						try {
							report = Report.readFromFile(curFile);
						} catch (Exception e) {
							new ErrorDialog(e).show(MainGUI.this);
							e.printStackTrace();
						}
						
						sidePanel.updateMonitors();
						sidePanel.reloadColList();
						scheduleRefresh();
					}
				}
			}
		});
		
		file.addSeparator();
		
		file.add(itm = new JMenuItem("Save Report"));
		itm.setMnemonic(KeyEvent.VK_S);
		itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, ActionEvent.CTRL_MASK));
		itm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ae) {
				saveReport();
			}
		});
		
		file.add(itm = new JMenuItem("Save Report As"));
		itm.setMnemonic(KeyEvent.VK_A);
		itm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ae) {
				saveReportAs();
			}
		});
		
		file.addSeparator();
        file.add(itm = new JMenuItem("Generate Excel Report"));
        itm.setMnemonic(KeyEvent.VK_A);
        itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_A, ActionEvent.CTRL_MASK));
        itm.addActionListener(e -> generateExcelReport());
		file.addSeparator();

		file.add(itm = new JMenuItem("Export Image"));
		itm.setMnemonic(KeyEvent.VK_X);
		itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, ActionEvent.CTRL_MASK));
		itm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ae) {
				int ret = saveImageDialog.show(MainGUI.this);
				
				if ( ret == JFileChooser.APPROVE_OPTION ) {
					BufferedImage img = getReport().getImage(14*saveImageDialog.getDPI());
					File f = saveImageDialog.getSelectedFile();
					try {
						ImageIO.write(img, CustomFileFilter.getExtension(f).toUpperCase(), f);

						// Open the image file with the user's default program
						Desktop.getDesktop().open(f);
					} catch (IOException e) {
						new ErrorDialog(e).show(MainGUI.this);
						e.printStackTrace();
					}
				}
			}
		});
		
		file.add(itm = new JMenuItem("Print"));
		itm.setMnemonic(KeyEvent.VK_P);
		itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_P, ActionEvent.CTRL_MASK));
		itm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ae) {
				try {
					REPORT_PRINTER.doPrint();
				} catch (Exception e) {
					new ErrorDialog(e).show(MainGUI.this);
				}
			}
		});
		
		file.add(itm = new JMenuItem("Page Setup"));
		itm.setMnemonic(KeyEvent.VK_U);
		itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_U, ActionEvent.CTRL_MASK));
		itm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ae) {
				try {
					REPORT_PRINTER.doPageSetup();
				} catch (Exception e) {
					new ErrorDialog(e).show(MainGUI.this);
				}
			}
		});
		
		file.addSeparator();
		
		file.add(itm = new JMenuItem("Quit"));
		itm.setMnemonic(KeyEvent.VK_Q);
		itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_Q, ActionEvent.CTRL_MASK));
		itm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ae) {
				if ( promptSave() )
					System.exit(0);
			}
		});
		
//		JMenu view = new JMenu("View");
//		view.setMnemonic(KeyEvent.VK_V);
//		menuBar.add(view);
//		
//		view.add(itm = new JMenuItem("Zoom In"));
//		itm.setMnemonic(KeyEvent.VK_I);
//		itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_PLUS, ActionEvent.CTRL_MASK));
//		itm.addActionListener(new ActionListener() {
//			public void actionPerformed(ActionEvent ae) {
//				// TODO
//			}
//		});
//		
//		view.add(itm = new JMenuItem("Zoom Out"));
//		itm.setMnemonic(KeyEvent.VK_O);
//		itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, ActionEvent.CTRL_MASK));
//		itm.addActionListener(new ActionListener() {
//			public void actionPerformed(ActionEvent ae) {
//				// TODO
//			}
//		});
//		
//		view.add(itm = new JMenuItem("Zoom Normal"));
//		itm.setMnemonic(KeyEvent.VK_R);
//		itm.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R, ActionEvent.CTRL_MASK));
//		itm.addActionListener(new ActionListener() {
//			public void actionPerformed(ActionEvent ae) {
//				// TODO
//			}
//		});
		
		
		JMenu help = new JMenu("Help");
		help.setMnemonic(KeyEvent.VK_H);
		menuBar.add(help);

		help.add(itm = new JMenuItem("About"));
		itm.setMnemonic(KeyEvent.VK_A);
		itm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ae) {
				AboutDialog.show(MainGUI.this);
			}
		});
		
		this.setJMenuBar(menuBar);
	}

	private void saveReport() {
		if ( curFile == null ) {
			if ( modified )
				saveReportAs();
			return;
		}
		
		try {
			getReport().writeToFile(curFile);
			modified = false;
		} catch (IOException e) {
			new ErrorDialog(e).show(MainGUI.this);
			e.printStackTrace();
		}
	}
	
	private boolean saveReportAs() {
        return new Dialogs
                .SaveFileDialog(this, "Save As...", "LVAM Files", "lvam")
                .show(curFile, saveImageDialog.getCurrentDirectory(), f  -> {
                    curFile = f;
                    saveReport();
                });
	}
	
	private boolean promptSave() {
		if ( !modified )
			return true;
		
		String s = curFile == null ? "Untitled" : curFile.getName();
		
		int ret = JOptionPane.showConfirmDialog(this, 
				"Report '" + s + "' has been modified. Save changes?",
				"Save Changes", JOptionPane.YES_NO_CANCEL_OPTION);
		
		if ( ret == JOptionPane.NO_OPTION )
			return true;
		else if ( ret == JOptionPane.CANCEL_OPTION )
			return false;
		
		if ( curFile != null ) {
			saveReport();
			return true;
		} else {
			return saveReportAs();
		}
	}

	private void generateExcelReport() {
		final JFrame that = this;
	    new Dialogs
                .SaveFileDialog(this,
                                "Save Excel Report As...",
                                "Microsoft Excel XML",
                                "xlsx")
                .show(null, saveImageDialog.getCurrentDirectory(), f -> {
                    try {

						final String conditionsName = JOptionPane.showInputDialog("Report name:");
						final JDialog dialog = new JDialog(that, "Generating report...", false);
						final JProgressBar jpb = new JProgressBar();
						jpb.setIndeterminate(true);
						jpb.setVisible(true);
						dialog.setSize(400, 50);
						dialog.setLayout(new BorderLayout());
						dialog.add(jpb);
						dialog.setLocationRelativeTo(null);
                        dialog.setVisible(true);

                        new Thread(() -> {
							try {
								ExcelExporter.writeReport(report, f, conditionsName);

								// Open file with desktop
								Desktop.getDesktop().open(f);
							} catch (IOException e) { throw new RuntimeException(e); }
							SwingUtilities.invokeLater(() -> {
								dialog.setVisible(false);
								dialog.dispose();

							});
						}).start();

                    } catch (Exception e) {
                        new Dialogs.ErrorDialog(e, "Excel report generation failed").show(this);
                        e.printStackTrace();
                    }
                });

    }
	
	private void setupScreen() {
		/* Nasty hack to maximize window. */
		this.addWindowListener(new WindowAdapter() {
			public void windowOpened(WindowEvent e) {
				setExtendedState(MAXIMIZED_BOTH);
			}
		});

		java.awt.GraphicsDevice[] devices = GraphicsEnvironment
				.getLocalGraphicsEnvironment().getScreenDevices();

		int x, y;
		DisplayMode dm = devices[0].getDisplayMode();
		
		if (devices.length > 1) {
			dm = devices[1].getDisplayMode();
		
			x = devices[0].getDisplayMode().getWidth()
					+ devices[1].getDisplayMode().getWidth() / 2;
			y = devices[1].getDisplayMode().getHeight() / 2;
			
		} else {
			x = dm.getWidth() / 2;
			y = dm.getHeight() / 2;
		}

		this.setSize(3 * dm.getWidth() / 4, 3 * dm.getHeight() / 4);
		
		x -= this.getWidth() / 2;
		y -= this.getHeight() / 2;
		
		this.setLocation(x, y);
	}

	public SaveImageDialog getSaveImageDialog() {
		return saveImageDialog;
	}
	
	public static void main(String[] args) throws Exception {
		if ( !Keyfile.load() ) {
			JOptionPane.showMessageDialog(null, 
					"Could not find a suitable keyfile. Please contact the software vendor.", 
					"LVAM Report Generator", 
					JOptionPane.ERROR_MESSAGE);
		} else {
			try {
				MainGUI mg = new MainGUI();
				mg.setVisible(true);
			} catch ( Exception e ) {
				new ErrorDialog(e).show(null);
			}
		}
	}
}
