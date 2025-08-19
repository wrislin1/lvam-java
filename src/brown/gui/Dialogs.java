package brown.gui;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.function.Consumer;

import javax.swing.*;
import javax.swing.filechooser.FileFilter;
import javax.swing.plaf.metal.MetalFileChooserUI;

public class Dialogs {
	public static class SaveImageDialog {
		private JFileChooser chooser = new JFileChooser();
		
		private File selectedFile = null;
		
		private int responseCode = 0;
		
		private JDialog dialog;
		
		private int dpi = 300;
		
		public SaveImageDialog() {
			addFileFilters();
		}
		
		public int show(final Window w) {
			dialog = new JDialog(w, "Export Image...", Dialog.ModalityType.APPLICATION_MODAL);
			dialog.setSize(chooser.getPreferredSize());
			dialog.setLocationRelativeTo(w);
			
			chooser.setControlButtonsAreShown(false);
			
			if ( selectedFile != null )
				chooser.setSelectedFile(selectedFile);
			
			dialog.setLayout(new BorderLayout());
			
			dialog.add(chooser, BorderLayout.CENTER);
			
			dialog.add(makeButtonPanel(), BorderLayout.SOUTH);
			
			responseCode = JFileChooser.CANCEL_OPTION;
			
			dialog.setVisible(true);		
			
			return responseCode;
		}
		
		private JPanel makeButtonPanel() {
			JButton options, export, cancel;
			
			JPanel ret = new JPanel();
			ret.setLayout(new BorderLayout());
			ret.setAlignmentX(JComponent.CENTER_ALIGNMENT);
			
			JPanel left = new JPanel();
			left.setLayout(new FlowLayout(FlowLayout.LEFT));
			left.add(options = new JButton("Options..."));
			
			JPanel right = new JPanel();
			right.setLayout(new FlowLayout(FlowLayout.CENTER));
			
			right.add(export = new JButton("Export"));
			right.add(cancel = new JButton("Cancel"));
			
			ret.add(left, BorderLayout.WEST);
			ret.add(right, BorderLayout.EAST);
			
			options.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					showOptions();
				}
			});
			
			cancel.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					responseCode = JFileChooser.CANCEL_OPTION;
					dialog.setVisible(false);
				}
			});
			
			ActionListener exportListener = new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					File f = chooser.getSelectedFile();

					// This is a workaround for a weird issue with the JFileChooser
					// https://stackoverflow.com/questions/38528744/jfilechooser-getselectedfile-return-null-when-implement-custom-action-button/38613969#38613969
					if(f == null) {
						MetalFileChooserUI ui = (MetalFileChooserUI) chooser.getUI();
						for(ActionListener a: ui.getDefaultButton(chooser).getActionListeners()) {
							a.actionPerformed(new ActionEvent(this, ActionEvent.ACTION_PERFORMED, null) { });
						}

						return;
					}


					ImageFilter imgFilter = new ImageFilter();
					
					if ( !imgFilter.accept(f) ) {
						if ( CustomFileFilter.getExtension(f) == null ) {
							f = new File(f.getAbsolutePath() + "." 
									+ ((CustomFileFilter) chooser.getFileFilter()).getExtensions()[0]);
						}
						if ( !imgFilter.accept(f) ) {
							JOptionPane.showMessageDialog(dialog, "Invalid filename for image.");
							return;
						}
					}
					
					if ( f.exists() ) {
						int ret = JOptionPane.showConfirmDialog(dialog, 
								"File '" + f.getName() + "' already exists. Overwrite?",
								"File exists",
								JOptionPane.YES_NO_OPTION);
						if ( ret != JOptionPane.YES_OPTION )
							return;
					}
					
					selectedFile = f;
					responseCode = JFileChooser.APPROVE_OPTION;
					dialog.setVisible(false);
				}
			};
			
			export.addActionListener(exportListener);
			chooser.addActionListener(exportListener);
			
			return ret;
		}
		
		public File getSelectedFile() {
			return selectedFile;
		}
		
		public void setCurrentDirectory(File dir) {
			chooser.setCurrentDirectory(dir);
		}
		
		public File getCurrentDirectory() {
			return chooser.getCurrentDirectory();
		}
		
		public int getDPI() {
			return dpi;
		}
		
		private void showOptions() {
			JPanel pan = new JPanel();
			pan.setLayout(new FlowLayout());
			
			pan.add(new JLabel("Resolution (dpi):"));
			
			JSpinner spin = new JSpinner();
			spin.setValue(dpi);
			SpinnerNumberModel model = (SpinnerNumberModel) spin.getModel();
			model.setStepSize(100);
			model.setMinimum(100);
			
			pan.add(spin);
			
			int ret = JOptionPane.showConfirmDialog(dialog, pan, "Image Options", 
					JOptionPane.PLAIN_MESSAGE | JOptionPane.OK_CANCEL_OPTION);
			if ( ret == JOptionPane.OK_OPTION ) {
				dpi = model.getNumber().intValue();
			}
		}
		
		private void addFileFilters() {
			chooser.setAcceptAllFileFilterUsed(false);
			chooser.addChoosableFileFilter(new CustomFileFilter("TIF Images", "tif", "tiff"));
			chooser.addChoosableFileFilter(new CustomFileFilter("GIF Images", "gif"));
			chooser.addChoosableFileFilter(new CustomFileFilter("JPEG Images", "jpg", "jpeg"));
			chooser.setFileFilter(new CustomFileFilter("PNG Images", "png"));			
		}
	}

	public static class SaveFileDialog {
		private Component mainComponent;
		private String dialogTitle;
		private FileFilter fileFilter;
		private String fileExtension;

		public SaveFileDialog(Component mainComponent,
							  String dialogTitle,
							  String fileFilterDescription,
							  String fileExtension) {
			this.mainComponent = mainComponent;
			this.dialogTitle = dialogTitle;
			this.fileFilter = new CustomFileFilter(fileFilterDescription, fileExtension);
			this.fileExtension = fileExtension;
		}

		public boolean show(Consumer<File> callback) {
		   return show(null, null, callback);
        }

		public boolean show(File curFile, File curDirectory, Consumer<File> callback) {
			JFileChooser jfc = new JFileChooser("Save As...");
			jfc.setAcceptAllFileFilterUsed(false);
			jfc.setFileFilter(this.fileFilter);

			if ( curFile == null ) {
				if (curDirectory != null) jfc.setCurrentDirectory(curDirectory);
			} else {
				jfc.setSelectedFile(curFile);
			}

			File f;
			while ( true ) {
				int ret = jfc.showSaveDialog(mainComponent);

				if ( ret != JFileChooser.APPROVE_OPTION )
					return false;

				f = jfc.getSelectedFile();

				if ( !jfc.getFileFilter().accept(f) ) {
					if ( CustomFileFilter.getExtension(f) == null ) {
						f = new File(f.getAbsolutePath() + "." + this.fileExtension);
					}
				}

				if ( f.exists() ) {
					ret = JOptionPane.showConfirmDialog(mainComponent,
							"File '" + f.getName() + "' already exists. Overwrite?",
							"File exists",
							JOptionPane.YES_NO_CANCEL_OPTION);
					if ( ret == JOptionPane.YES_OPTION )
						break;
					else if ( ret == JOptionPane.CANCEL_OPTION )
						return false;
				} else {
					break;
				}
			}

			curFile = f;
			callback.accept(curFile);
			return true;
		}

	}
	
	public static class ImageFilter extends CustomFileFilter {
		public ImageFilter() {
			super("All Images", "png", "jpeg", "jpg", "tiff", "tif", "gif");
		}
	}
	
	public static class CustomFileFilter extends FileFilter {
		private final String description;
		private final String[] extensions;
		
		public CustomFileFilter(String description, String... extensions) {
			this.description = description;
			this.extensions = extensions;
		}
		
		public String[] getExtensions() {
			return extensions;
		}

		@Override
		public boolean accept(File f) {
			// In some cases, the File may inexplicably be null. In those cases,
			// we will just assume, perhaps incorrectly, that the selected File
			// is a valid File for this filter.
			if (f == null) return true;

			if (f.isDirectory()) {
	            return true;
	        }

	        String extension = getExtension(f);
	        if ( extension == null ) 
	        	return false;
	            
	        for ( String s : extensions )
	        	if ( s.equalsIgnoreCase(extension) )
	        		return true;

	        return false;
		}

		@Override
		public String getDescription() {
			String ret = description + " (";
			boolean first = true;
			for ( String s : extensions ) {
				if ( !first )
					ret += "; ";
				ret += "*." + s;
				first = false;
			}
			
			return ret + ")";
		}
		
		public static String getExtension(File f) {
	        String ext = null;
	        String s = f.getName();
	        int i = s.lastIndexOf('.');

	        if (i > 0 &&  i < s.length() - 1) {
	            ext = s.substring(i+1).toLowerCase();
	        }
	        return ext;
	    }
	}
	
	public static class ErrorDialog {
		private final Throwable ERR;
		private final String MESSAGE;

		public ErrorDialog(Throwable e) {
			this(e, "An unknown error has occurred.");
		}

        public ErrorDialog(Throwable e, String message) {
            this.ERR = e;
            this.MESSAGE = message;
        }

		public void show(final Window w) {
			SwingUtilities.invokeLater(new Runnable() {
				public void run() {
					JPanel pan = new JPanel();
					
					pan.setLayout(new BorderLayout());

					JLabel lbl = new JLabel(MESSAGE);
					lbl.setMinimumSize(new Dimension(10, 50));
					pan.add(lbl, BorderLayout.NORTH);
					
					JTextPane text = new JTextPane();
					text.setText(MESSAGE + "\n\n" + getStackTrace());
					

					text.setPreferredSize(new Dimension(450, 500));
					text.setEditable(false);
					text.setBackground(new JPanel().getBackground());
					
					JScrollPane scroll = new JScrollPane(text);

					pan.add(scroll);

					text.setCaretPosition(0);
					
					JOptionPane.showMessageDialog(w, pan, "Error",
							JOptionPane.ERROR_MESSAGE | JOptionPane.OK_OPTION);		
				}
			});
		}
		
		private String getStackTrace() {
			StringWriter result = new StringWriter();
			PrintWriter pw = new PrintWriter(result);
			ERR.printStackTrace(pw);
			return result.toString();
		}
	}
	
//	private static void foo (int n) {
//		if ( n <= 0 )
//			throw new RuntimeException("Foo!");
//		foo(n - 1);
//	}
//	
//	public static void main(String[] args) {
//		try {
////			Integer.parseInt("FOOBAR!");
//			foo ( 100 );
//		} catch (Exception e) {
//			new ErrorDialog(e).show(null);
//		}
//		
//	}
}
