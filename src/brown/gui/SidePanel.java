package brown.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.AbstractMap.SimpleEntry;
import java.util.LinkedList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.ListCellRenderer;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.filechooser.FileFilter;

import brown.core.IntersectionSummary;
import brown.core.Report.Column;
import brown.gui.Dialogs.CustomFileFilter;
import brown.gui.Dialogs.ImageFilter;

public class SidePanel extends JPanel {
	private static final long serialVersionUID = 1L;

	private final MainGUI MAIN;
	
	private ColumnList colList;
	private BlockList blockList;
	private MonitorPanel titleField;
	
	private List<MonitorPanel> monitors = new LinkedList<MonitorPanel>();
	
	private JLabel errorLabel;
	
	public SidePanel(MainGUI main) {
		this.MAIN = main;
		
		JPanel mainPan = new JPanel ( );
		mainPan.setLayout( new BoxLayout(mainPan, BoxLayout.Y_AXIS));
		
		mainPan.add(makeBasicsPan());
		mainPan.add(makeColumnsPan());
		
		JPanel leftFill = new JPanel();
		leftFill.setMinimumSize(new Dimension ( 2,
			(int) leftFill.getMinimumSize().getHeight() ));
		
		JPanel pan = new JPanel();
		pan.setLayout(new BorderLayout());
		pan.add(leftFill, BorderLayout.WEST);
		
		JPanel panX = new JPanel();
		panX.setLayout(new BorderLayout());
		panX.add(pan, BorderLayout.NORTH);
		panX.add(new JPanel());
		mainPan.add(panX);
		
		mainPan.add(Box.createVerticalGlue());
		
//		JScrollPane scroll = new JScrollPane ( mainPan );
//		this.setLayout( new BorderLayout() );
//		this.add(scroll);
		
		this.setLayout(new BorderLayout());
		this.add(mainPan, BorderLayout.CENTER);
		
		errorLabel = new JLabel(createImageIcon("icons/error.png"));
		errorLabel.setForeground(Color.RED);
//		errorLabel.setHorizontalAlignment(JLabel.LEFT);
		errorLabel.setText("No file specified.");
		errorLabel.setVisible(false);
		this.add(errorLabel, BorderLayout.SOUTH);
		
		updateMonitors();
	}
	
	public Column getCurrentColumn() {
		return colList.getSelectedColumn();
	}
	
	private JPanel makeBasicsPan() {
		MonitorPanel titleField = new MonitoredTextField(MonitorType.REPORT, "title");
		MonitorPanel subTitleField = new MonitoredTextField(MonitorType.REPORT, "subtitle");
		MonitorPanel subSubTitleField = new MonitoredTextField(MonitorType.REPORT, "subtitle2");

		FileField imgField = new FileField(MonitorType.REPORT, "overviewImage");
		imgField.setFileFilter(new ImageFilter());
		imgField.setAcceptAllFilterUsed(false);
		
		addMonitors(titleField, subTitleField, subSubTitleField, imgField);
		
		return makeSubPanel( "Overview", false,
				makeLabeledComponent( "Title:", titleField ),
				makeLabeledComponent( "Subtitle #1:", subTitleField),
				makeLabeledComponent( "Subtitle #2:", subSubTitleField),
				makeLabeledComponent( "Image:", imgField) );
	}
	
	private JPanel makeColumnsPan() {
		colList = new ColumnList();
		
		titleField = new MonitoredTextField(MonitorType.COLUMN, "title");
		MonitorPanel subTitleField = new MonitoredTextField(MonitorType.COLUMN, "subtitle");
		
		FileField amFile = new FileField(MonitorType.COLUMN, "amFile");
		FileField pmFile = new FileField(MonitorType.COLUMN, "pmFile");

		FileFilter txtFilter = new CustomFileFilter("Text Files", "txt");
		amFile.setFileFilter(txtFilter);
		pmFile.setFileFilter(txtFilter);
		
		addMonitors(titleField, subTitleField, amFile, pmFile);
		
		blockList = new BlockList();
		
		ChangeListener cl = new ChangeListener() {
			@Override
			public void stateChanged(ChangeEvent e) {
				try {
					getCurrentColumn().rebuildDefaultIntersectionList();
					errorLabel.setVisible(false);
//					MAIN.pack();
				} catch (Exception err) {
					errorLabel.setText("Incompatible files!");
					errorLabel.setVisible(true);
					new Dialogs.ErrorDialog(err, "The two files you selected are incompatible with each other. "
						+ "Note that both the AM and the PM file must contain data on the exact same intersections.").show(MAIN);
//					MAIN.pack();
				}
			}
		};
		
		amFile.addChangeListener(cl);
		pmFile.addChangeListener(cl);
		
		return makeSubPanel("Columns", false,
				colList,
				new JPanel(),
				makeLabeledComponent( "Title:", titleField ),
				makeLabeledComponent( "Subtitle:", subTitleField ),
				new JPanel(),
				makeLabeledComponent( "AM File:", amFile ),
				makeLabeledComponent( "PM File:", pmFile ),
				new JPanel(),
				blockList);
	}
	
	private void addMonitors(MonitorPanel... mps) {
		for ( MonitorPanel mp : mps )
			monitors.add(mp);
	}
	
	public void updateMonitors() {
		this.updateMonitors(new MonitorPanel[] {});
	}
	
	private void updateMonitors(MonitorPanel... ignore) {
		boolean doIgnore;
		for ( MonitorPanel mp : monitors ) {
			doIgnore = false;
			for ( MonitorPanel mp2 : ignore ) {
				if ( mp.equals(mp2) ) {
					doIgnore = true;
					break;
				}
			}
			if ( !doIgnore )
				mp.reload();
		}
		
		blockList.reload();
//		MAIN.scheduleRefresh();
	}
	
	public void reloadColList() {
		colList.reload();
	}
	
	private class MonitoredTextField extends MonitorPanel {
		private static final long serialVersionUID = 1L;
		
		private JTextField field;

		public MonitoredTextField(MonitorType type, String property) {
			super(type, property);
			
			this.setLayout(new BorderLayout());
			this.add(field = new JTextField());
			
			field.addKeyListener(new KeyAdapter() {
				@Override
				public void keyReleased(KeyEvent e) {
					if ( !e.isActionKey() )
						updateProperty(field.getText());
				}
			});
			
			field.addFocusListener(new FocusAdapter() {
				public void focusLost(FocusEvent e) {
					updateProperty(field.getText(), false);
				}
				
			});
		}
		
		@Override
		public void reload() {
			field.setEditable(getTarget() != null);
			
			field.setText(readProperty());
		}
	}
	

	private File lastChosenDirectory = null;
	
	private class FileField extends MonitorPanel {
		private static final long serialVersionUID = 1L;
		
		private JButton browse;
		private JTextField field;
		
		private FileFilter fileFilter = null;
		private boolean acceptAllFilterUsed = true;
		
		private List<ChangeListener> changeListeners = new LinkedList<ChangeListener>();
		
		public FileField(MonitorType type, String property) {
			super(type, property);
			this.setLayout(new BorderLayout());
			
			field = new JTextField();
			field.setEditable(false);
			browse = new JButton("...");
			
			this.add(field, BorderLayout.CENTER);
			this.add(browse, BorderLayout.EAST);
			
			browse.addActionListener(new ActionListener() {
				@Override
				public void actionPerformed(ActionEvent e) {
					JFileChooser fc = new JFileChooser();
					
					if ( lastChosenDirectory != null )
						fc.setCurrentDirectory(lastChosenDirectory);
					
					fc.setAcceptAllFileFilterUsed(isAcceptAllFilterUsed());
					
					if ( getFileFilter() != null )
						fc.setFileFilter(getFileFilter());
					
					int ret = fc.showOpenDialog(MAIN);
					
					if ( ret == JFileChooser.APPROVE_OPTION ) {
						File f = fc.getSelectedFile();
						lastChosenDirectory = f.getParentFile();
						
						if ( MAIN.getSaveImageDialog().getSelectedFile() == null )
							MAIN.getSaveImageDialog().setCurrentDirectory(lastChosenDirectory);
						
						updateProperty(fc.getSelectedFile().getPath());
						
						for ( ChangeListener cl : changeListeners )
							cl.stateChanged(null);

						try {
                            updateMonitors();
						} catch (Exception err) {
							new Dialogs.ErrorDialog(
									err,
									"An error has occurred while attempting to parse the file you selected.")
									.show(MAIN);

							err.printStackTrace();
						}
						MAIN.scheduleRefresh();
					}
					
				}
			});
			
			field.addMouseListener(new MouseAdapter() {
				@Override
				public void mousePressed(MouseEvent e) {
					if ( e.isPopupTrigger() && browse.isEnabled() )
						showPopup(e);
				}

				@Override
				public void mouseReleased(MouseEvent e) {
					if ( e.isPopupTrigger() && browse.isEnabled() )
						showPopup(e);
				}
			});
		}
		
		public void showPopup(MouseEvent e) {
			JPopupMenu popup = new JPopupMenu();
			JMenuItem clearItem = new JMenuItem("Clear...");
			clearItem.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent ae) {
					updateProperty("");
					
					for ( ChangeListener cl : changeListeners )
						cl.stateChanged(null);
					
					updateMonitors();
					MAIN.scheduleRefresh();
				}
			});
			popup.add(clearItem);
			popup.show(e.getComponent(), e.getX(), e.getY());
		}
	
		public void addChangeListener(ChangeListener cl) {
			changeListeners.add(cl);
		}
		
		public FileFilter getFileFilter() {
			return fileFilter;
		}

		public void setFileFilter(FileFilter fileFilter) {
			this.fileFilter = fileFilter;
		}

		public boolean isAcceptAllFilterUsed() {
			return acceptAllFilterUsed;
		}

		public void setAcceptAllFilterUsed(boolean acceptAllFilterUsed) {
			this.acceptAllFilterUsed = acceptAllFilterUsed;
		}

		@Override
		public void reload() {
			browse.setEnabled(getTarget() != null);
			field.setText(readProperty());
		}
	}
	
	private class ColumnList extends JPanel {
		private static final long serialVersionUID = 1L;
		
		private JList list;
		private DefaultListModel listModel = new DefaultListModel();
		
		private boolean tempIgnoreChanges = false;
		
		public ColumnList() {
			this.setLayout(new BorderLayout());

//			this.setMinimumSize(new Dimension(this.getMinimumSize().width, 140));
//			this.setPreferredSize(new Dimension(this.getPreferredSize().width, this.getMinimumSize().height));
			
			list = new JList(listModel);
			list.setMinimumSize(new Dimension(0, 500));
			list.setLayoutOrientation(JList.VERTICAL);
			
			list.addListSelectionListener(new ListSelectionListener() {
				@Override
				public void valueChanged(ListSelectionEvent e) {
					if ( !tempIgnoreChanges )
						SidePanel.this.updateMonitors();
				}
			});
			
			JScrollPane listScroller = new JScrollPane(list);
			
			this.add(listScroller, BorderLayout.CENTER);
			
			this.add(makeButtonPanel(), BorderLayout.EAST);
		}
		
		private JToolBar makeButtonPanel() {
			JToolBar ret = new JToolBar(JToolBar.VERTICAL);
			ret.setFloatable(false);
			
			JButton addBtn = new JButton(createImageIcon("icons/add.png"));
			JButton delBtn = new JButton(createImageIcon("icons/delete.png"));
			JButton upBtn = new JButton(createImageIcon("icons/arrow_up.png"));
			JButton dnBtn = new JButton(createImageIcon("icons/arrow_down.png"));
			
			ret.add(addBtn);
			ret.add(delBtn);
			ret.add(upBtn);
			ret.add(dnBtn);

			/* Add button. */
			addBtn.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent ae) {
					Column c = new Column();
					c.setTitle("Untitled");
					c.setSubtitle("");
					MAIN.getReport().getColumns().add(c);
					reload();
					list.setSelectedIndex(listModel.getSize() - 1);
					updateMonitors();
					MAIN.markDirty();
					MAIN.scheduleRefresh();
				}
			});
			
			/* Delete button. */
			delBtn.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent ae) {
					int curSelected = list.getSelectedIndex();
					List<Column> cols = MAIN.getReport().getColumns();
					
					if ( curSelected < 0 || curSelected >= cols.size() )
						return;
					
					cols.remove(curSelected);
					reload();
					
					if ( curSelected == 0 )
						list.setSelectedIndex(0);
					else
						list.setSelectedIndex(curSelected - 1);
					SidePanel.this.updateMonitors();
					MAIN.markDirty();
					MAIN.scheduleRefresh();
				}
			});
			
			/* Up button. */
			upBtn.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent ae) {
					int curSelected = list.getSelectedIndex();
					List<Column> cols = MAIN.getReport().getColumns();
					
					if ( curSelected <= 0 || curSelected >= cols.size() )
						return;
				
					Column selectedCol = cols.get(curSelected);
					
					cols.remove(curSelected);
					cols.add(curSelected - 1, selectedCol);
					
					reload();
					
					list.setSelectedIndex(curSelected - 1);
					
					SidePanel.this.updateMonitors();
					MAIN.markDirty();
					MAIN.scheduleRefresh();
				}
			});
			
			/* Down button. */
			dnBtn.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent ae) {
					int curSelected = list.getSelectedIndex();
					List<Column> cols = MAIN.getReport().getColumns();
					
					if ( curSelected < 0 || curSelected >= cols.size() - 1 )
						return;
				
					Column selectedCol = cols.get(curSelected);
					
					cols.remove(curSelected);
					cols.add(curSelected + 1, selectedCol);
					
					reload();
					
					list.setSelectedIndex(curSelected + 1);
					
					SidePanel.this.updateMonitors();
					MAIN.markDirty();
					MAIN.scheduleRefresh();
				}
			});
			
			return ret;
		}
		
		public void reload() {
			tempIgnoreChanges = true;
			
			int curSelected = list.getSelectedIndex();
			listModel.clear();
			
			for ( Column c : MAIN.getReport().getColumns() ) {
				listModel.addElement(c.getTitle() + " " + c.getSubtitle());
			}
			
			list.setSelectedIndex(curSelected);
			
			tempIgnoreChanges = false;
		}
		
		public void updateCurrent() {
			Column c = getSelectedColumn();
			if ( c != null )
				listModel.set(list.getSelectedIndex(), 
						c.getTitle() + " " + c.getSubtitle());
		}
		
		public Column getSelectedColumn() {
			int curSelected = list.getSelectedIndex();
			if ( curSelected >= 0 && curSelected < MAIN.getReport().getColumns().size() )
				return MAIN.getReport().getColumns().get(curSelected);
			else
				return null;
		}
	}
	
	private class BlockList extends JPanel {
		private static final long serialVersionUID = 1L;
		
		private JList list;
		private DefaultListModel listModel = new DefaultListModel();
		
		public BlockList() {
			this.setLayout(new BorderLayout());

			this.setMinimumSize(new Dimension(this.getMinimumSize().width, 200));
			this.setPreferredSize(new Dimension(this.getPreferredSize().width, this.getMinimumSize().height));
			
			list = new JList(listModel);
			list.setMinimumSize(new Dimension(0, 500));
			list.setLayoutOrientation(JList.VERTICAL);
			
			list.setCellRenderer(new BlockListRenderer());
			
			list.setBackground(this.getBackground());
			
			list.addMouseListener(new MouseAdapter() {
				public void mouseClicked(MouseEvent event) {
					JList list = (JList) event.getSource();
					int index = list.locationToIndex(event.getPoint());
					
					if ( getCurrentColumn() == null || index < 0 || index >= getCurrentColumn().getIntersections().size() )
						return;
					
					SimpleEntry<Integer, Boolean> e = getCurrentColumn().getIntersections().get(index);
					e.setValue(!e.getValue());
					
					list.repaint(list.getCellBounds(index, index));
					
					MAIN.markDirty();
					MAIN.scheduleRefresh();
				}
			});
			
			JScrollPane listScroller = new JScrollPane(list);
			listScroller.setBorder(BorderFactory.createEmptyBorder());
			
			this.add(listScroller, BorderLayout.CENTER);
		}
		
		
		public void reload() {
			int curSelected = list.getSelectedIndex();
			listModel.clear();
			
			if ( getCurrentColumn() == null || getCurrentColumn().getIntersections() == null )
				return;
			
			List<IntersectionSummary> summaries;
			
			try {
				summaries = getCurrentColumn().getAMSummaries();
			} catch (Exception e) {
				return;
			}
			
			for ( SimpleEntry<Integer, Boolean> e : getCurrentColumn().getIntersections() ) {
				if ( e.getKey() >= 0 && e.getKey() < summaries.size() )
					listModel.addElement(summaries.get(e.getKey()).getCaption());
			}
			
			list.setSelectedIndex(curSelected);
		}
	}
	
	public class BlockListRenderer extends JCheckBox implements ListCellRenderer {
		private static final long serialVersionUID = 1L;

		@Override
		public Component getListCellRendererComponent(JList list, Object value,
				int index, boolean isSelected, boolean cellHasFocus) {
			setEnabled(list.isEnabled());
			
			if ( getCurrentColumn() == null || index >= getCurrentColumn().getIntersections().size() )
				return new JLabel("");
			
			setSelected(getCurrentColumn().getIntersections().get(index).getValue());
			setText(value.toString());
			
			setFont(list.getFont());
			setBackground(list.getBackground());
			setForeground(list.getForeground());
			
			return this;
		}
		
	}

	private static ImageIcon createImageIcon(String path) {
	    try {
			java.net.URL imgURL = SidePanel.class.getResource(path);
		    return new ImageIcon(imgURL);
	    } catch (Exception e) {
	    	throw new RuntimeException("Could not find icon: " + path, e);
	    }
	}
	
	private enum MonitorType {
		REPORT {
			public Object getTarget(SidePanel p) {
				return p.MAIN.getReport();
			}
		},
		COLUMN {
			public Object getTarget(SidePanel p) {
				return p.getCurrentColumn();
			}
		};
		
		public abstract Object getTarget(SidePanel p);
	}
	
	private abstract class MonitorPanel extends JPanel {
		private static final long serialVersionUID = 1L;

		private MonitorType type;
		private String property;
		
		public MonitorPanel(MonitorType type, String property) {
			this.type = type;
			this.property = property;
		}
		
		public Object getTarget() {
			return type.getTarget(SidePanel.this);
		}
		
		private String getCapitalPropertyName() {
			return property.substring(0, 1).toUpperCase() + property.substring(1);
		}
		
		protected void updateProperty(String newVal) {
			updateProperty(newVal, true);
		}
		
		protected void updateProperty(String newVal, boolean markDirty) {
			try {
				Method m = getTarget().getClass().getMethod("set" + getCapitalPropertyName(), String.class);
				synchronized ( MAIN.getReport() ) {
					m.invoke(getTarget(), newVal);
					colList.updateCurrent();
				}
//				colList.reload();
				
				MAIN.scheduleRefresh();
				if ( markDirty )
					MAIN.markDirty();
//				updateMonitors(this);
			} catch (Exception e) {
				throw new RuntimeException(e);
			}
		}
		
		protected String readProperty() {
			if ( getTarget() == null )
				return "";
			
			try {
				Method m = getTarget().getClass().getMethod("get" + getCapitalPropertyName());
				return m.invoke(getTarget()).toString();
			} catch (Exception e) {
				throw new RuntimeException("Reading property: " + property, e);
			}
		}
		
		public abstract void reload();
	}
	
	private static JPanel makeSubPanel ( String caption, boolean twoPerRow, JComponent... components ) {
        JPanel ret = new JPanel();
        ret.setLayout( new BorderLayout() );
       
        JLabel capLabel = new JLabel ( caption );
        capLabel.setFont( new Font ( "Arial", Font.BOLD, 14 ) );
        ret.add( capLabel, BorderLayout.NORTH );
       
        JPanel centerPanel = new JPanel ( );
        centerPanel.setLayout( new BorderLayout() );
        centerPanel.add( new JPanel(), BorderLayout.WEST );
       
        JPanel gridPanel = new JPanel();
        gridPanel.setLayout( new BoxLayout(gridPanel, BoxLayout.Y_AXIS) );
       
        centerPanel.add( new JSeparator(), BorderLayout.NORTH );
       
        gridPanel.add( new Box.Filler(
                        new Dimension ( gridPanel.getMinimumSize().width, 2),
                        new Dimension ( gridPanel.getPreferredSize().width, 2),
                        new Dimension ( Short.MAX_VALUE, 2)) );
       
        for ( int i = 0; i < components.length - (twoPerRow?1:0); i += (twoPerRow?2:1) ) {
                JPanel tmpPan = new JPanel();
               
                if ( twoPerRow ) {
            		if ( components[i] == null && components[i+1] == null ) {
            			gridPanel.add( new Box.Filler(
                                new Dimension ( gridPanel.getMinimumSize().width, 2),
                                new Dimension ( gridPanel.getPreferredSize().width, 2),
                                new Dimension ( Short.MAX_VALUE, 2)) );        			
            		} else {
                        tmpPan.setLayout( new GridLayout ( 1, 2 ) );
                        tmpPan.add( components[i] );
                        tmpPan.add( components[i + 1] );
            		}
                } else {
                	if ( components[i] == null) {
            			gridPanel.add( new Box.Filler(
                                new Dimension ( gridPanel.getMinimumSize().width, 2),
                                new Dimension ( gridPanel.getPreferredSize().width, 2),
                                new Dimension ( Short.MAX_VALUE, 2)) );        			
            		} else {
                        tmpPan.setLayout( new GridLayout ( 1, 1 ) );
                        tmpPan.add( components[i] );
            		}
                }
               
                tmpPan.setMaximumSize( new Dimension( tmpPan.getMaximumSize().width, tmpPan.getMinimumSize().height ) );
               
                gridPanel.add( tmpPan );
        }
       
        gridPanel.add( new Box.Filler(
                        new Dimension ( gridPanel.getMinimumSize().width, 10),
                        new Dimension ( gridPanel.getPreferredSize().width, 10),
                        new Dimension ( Short.MAX_VALUE, 10)) );
       
        centerPanel.add( gridPanel, BorderLayout.CENTER );
       
        ret.add( centerPanel, BorderLayout.CENTER );
       
        ret.setMaximumSize( new Dimension ( ret.getMaximumSize().width, ret.getMinimumSize().height ) );
       
        return ret;
    }
	
	
    
    private static JPanel makeLabeledComponent ( String label, JComponent component ) {
    	JPanel ret = new JPanel();
    	ret.setLayout( new BorderLayout() );
    	
    	JLabel lbl = new JLabel(label);
    	lbl.setMinimumSize(new Dimension(100, lbl.getMinimumSize().height));
    	lbl.setPreferredSize(lbl.getMinimumSize());
    	
    	
    	ret.add( lbl, BorderLayout.WEST );
    	ret.add( component, BorderLayout.CENTER );
    	
    	return ret;
    }
}
