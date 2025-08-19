package brown.gui;

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;

import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

import brown.core.IntersectionBlock;
import brown.core.Report;

public class ReportVisualizer extends JPanel implements MouseListener {
	private static final long serialVersionUID = 1L;

	private final MainGUI MAIN;
	
	private BufferedImage vImg; //VolatileImage vImg;
	
	public ReportVisualizer(MainGUI main) {
		this.MAIN = main;
		this.addMouseListener(this);
	}
	
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D) g;
		
		synchronized (this) {
			g2.drawImage(vImg, 0, 0, null);	
		}
	}
	
	public void regen() {
		synchronized (this) {
			Report r = MAIN.getReport();
			validateImage();
			
			Graphics2D imgCtx = vImg.createGraphics();
			
			imgCtx.setColor(this.getBackground());
			imgCtx.fillRect(0, 0, getWidth(), getHeight());

			double w = getWidth();
			double h = r.getPreferredHeight(w);
			double startX = 0.0;

			if (h > getHeight()) {
				h = getHeight();
				w = r.getPreferredWidth(h);
				startX = (getWidth() - w) * 0.5;
			}
			double startY = getHeight() * 0.5 - h * 0.5;
			
			synchronized ( r ) {
				IntersectionBlock.getTempTree().clear();
				IntersectionBlock.unlockTempTree();
				r.render(imgCtx, (int) startX, (int) startY, (int) w);
				IntersectionBlock.lockTempTree();
			}
			
			imgCtx.dispose();
		}
	}
	
	private void validateImage() {
		if ( vImg != null && vImg.getHeight() == getHeight() && vImg.getWidth() == getWidth() )
			return;
		
//		GraphicsEnvironment ge = GraphicsEnvironment.getLocalGraphicsEnvironment();
//		GraphicsConfiguration gc = ge.getDefaultScreenDevice().getDefaultConfiguration();
//
//		vImg = gc.createCompatibleVolatileImage(getWidth(), getHeight());
		
		vImg = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_RGB);
	}

	@Override
	public void mouseClicked(MouseEvent e) {
		if ( e.getButton() == MouseEvent.BUTTON1 && e.getClickCount() > 1 ) {
			copyBlock(blockAt(e.getPoint()));
		} 
	}
	
	private IntersectionBlock blockAt(Point p) {
		return IntersectionBlock.getTempTree().find(p);
	}
	
	private void copyBlock(IntersectionBlock block) {
		if ( block != null )
			block.copy(800);
	}
	
	private void showPopup(MouseEvent e) {
		final IntersectionBlock block = blockAt(e.getPoint());
		if ( block != null ) {
			JPopupMenu popup = new JPopupMenu();
			JMenuItem copyItem = new JMenuItem("Copy block...");
			copyItem.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent ae) {
					copyBlock(block);
				}
			});
			popup.add(copyItem);
			popup.show(e.getComponent(), e.getX(), e.getY());
		}
	}

	@Override
	public void mousePressed(MouseEvent e) {
		if ( e.isPopupTrigger() )
			showPopup(e);
	}

	@Override
	public void mouseReleased(MouseEvent e) {
		if ( e.isPopupTrigger() )
			showPopup(e);
	}

	@Override
	public void mouseEntered(MouseEvent e) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void mouseExited(MouseEvent e) {
		// TODO Auto-generated method stub
		
	}
}
