package brown.gui;

import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.Window;

import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;
import javax.swing.text.html.HTMLEditorKit;

public class AboutDialog {
	private static final int MAJOR_VERSION = 1;
	private static final int MINOR_VERSION = 5;
	private static final int REVISION = 4;
	
	public static void show(Window w) {
		JEditorPane lbl = new JEditorPane();
		HTMLEditorKit kit = new HTMLEditorKit();
		lbl.setEditorKit(kit);
		
		lbl.setEditable(false);
		
		JLabel tmp = new JLabel();
		
		lbl.setBackground(tmp.getBackground());
		
		lbl.setText(getText());
		lbl.setPreferredSize(new Dimension(450, 300));
		
		lbl.addHyperlinkListener(new HyperlinkListener() {
			@Override
			public void hyperlinkUpdate(HyperlinkEvent e) {
				if ( e.getEventType() != HyperlinkEvent.EventType.ACTIVATED )
					return;
				if ( Desktop.isDesktopSupported() ) {
					Desktop desktop = Desktop.getDesktop();
					try {
						desktop.browse(e.getURL().toURI());
					} catch ( Exception err ) {
						err.printStackTrace();
					}
				}
			}
		});
		
		JOptionPane.showMessageDialog(w, lbl, "About", JOptionPane.OK_OPTION | JOptionPane.QUESTION_MESSAGE);
	}
	
	private static String getText() {
		StringBuffer ret = new StringBuffer();
		
		ret.append("<html>");
		
		ret.append("<h3>LVAM Report Generator<br />");
		ret.append(String.format("Version %d.%d.%d</h3>", MAJOR_VERSION, MINOR_VERSION, REVISION));
		
		ret.append("<p>Copyright &copy; 2012 by Daniel C. Cannon and Terry O. Brown<br />");
		ret.append("All rights reserved.</p>");
		ret.append("<br />");
		ret.append(getCopyrightNotice());
		
		ret.append("<br />");
		ret.append(getFamFamFamNotice());
		
		ret.append("</html>");
		
		return ret.toString();
	}
	
	private static String getCopyrightNotice() {
		StringBuffer ret = new StringBuffer();
		
		ret.append("<p align=\"justify\">");
		ret.append("This program is distributed in the hope that it will be useful, ");
		ret.append("but WITHOUT ANY WARRANTY; without even the implied warranty of ");
		ret.append("MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. ");
		ret.append("</p>");
		
		return ret.toString();
	}
	
	private static String getFamFamFamNotice() {
		StringBuffer ret = new StringBuffer();
		
		ret.append("<p align=\"justify\">");
		ret.append("<a href=\"http://www.famfamfam.com/lab/icons/silk/\">");
		ret.append("FAMFAMFAM Silk Icons</a> are Copyright &copy; Mark James, ");
		ret.append("used under a ");
		ret.append("<a href=\"http://creativecommons.org/licenses/by/2.5/\">");
		ret.append("Creative Commons Attribution 2.5 License</a>.");
		
		return ret.toString();
	}
	
	public static void main(String[] args) {
		AboutDialog.show(null);
	}
}
