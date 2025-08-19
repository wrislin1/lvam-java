package brown.core;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPanel;

import brown.core.IntersectionSummary.Heading;
import brown.util.GraphicUtil;
import brown.util.PlanarSearchTree;

public class IntersectionBlock extends Block {

	private final IntersectionSummary AM;
	private final IntersectionSummary PM;
	
	/** The origin of the border box. */
	private static final int OX = 1, OY = 1;
	
	/** The height and width of the caption box. */ 
	private static final int CAP_HEIGHT = 6; // CAP_WIDTH = 100 - 10 - 2 * OX;
	
	/** The lower-left corner of the border box. */
	private static final int BORDER_LL = 100 - 1 - CAP_HEIGHT / 2;
	
	/** The x-offset of the caption box from the border box. */
	private static final int CAP_OFF = 5 + OX;
	
	private static final int STATBOX_WIDTH = 30, STATBOX_HEIGHT = 10; 
	
	private static final int CENTER_X = 50;
	private static final int CENTER_Y = 47;
	
	private static PlanarSearchTree<IntersectionBlock> tempTree = new PlanarSearchTree<IntersectionBlock>();
	private static boolean tempTreeLocked = true;
	
	public IntersectionBlock(IntersectionSummary am, IntersectionSummary pm) {
		this.AM = am;
		this.PM = pm;
	
		if ( !am.getCaption().equals(pm.getCaption()) )
			throw new IllegalArgumentException("AM and PM summaries describe different intersections.");
	}
	
	@Override
	public double getPreferredHeight(double width) {
		return width;
	}
	
	@Override
	public void render(Graphics2D g2, int x, int y, int width) {
		AffineTransform originalTransform = applyTransform(g2, x, y, width / 100.0, width / 100.0); //g2.getTransform();
		
		if ( !tempTreeLocked ) {
			Shape s = g2.getTransform().createTransformedShape(new Rectangle(0, 0, width, width));
			tempTree.put(s, this);
		}
		
		
		/* Set drawing defaults. */
		g2.setColor(Color.BLACK);
		g2.setStroke(new BasicStroke(0.5f));
		
//		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		
		drawBorder(g2);
		drawCaption(g2);
		drawStatBox(g2);
		// TODO: Fonts??
		
		
		
		new ApproachRenderer(AM, PM, Heading.EAST).render(g2, CENTER_X - 7, CENTER_Y);
		new ApproachRenderer(AM, PM, Heading.WEST).render(g2, CENTER_X + 7, CENTER_Y);
		
		new ApproachRenderer(AM, PM, Heading.SOUTH).render(g2, CENTER_X, CENTER_Y - 7);
		new ApproachRenderer(AM, PM, Heading.NORTH).render(g2, CENTER_X, CENTER_Y + 7);

		drawNumber(g2);
		
		g2.setTransform(originalTransform);
	}

	/**
	 * Draws the primary border.
	 * @param g2
	 */
	private void drawBorder(Graphics2D g2) {
		g2.drawLine(OX,     OY, OX,     BORDER_LL);
		g2.drawLine(OX,     OY, 100-OX, OY);
		g2.drawLine(100-OX, OY, 100-OX, BORDER_LL);
		
		g2.drawLine(OX,             BORDER_LL, CAP_OFF, BORDER_LL);
		g2.drawLine(100 - CAP_OFF, BORDER_LL, 100-OX,       BORDER_LL);
	}

	/**
	 * Draws the caption box.
	 * @param g2
	 */
	private void drawCaption(Graphics2D g2) {
		g2.drawRect(CAP_OFF, BORDER_LL - CAP_HEIGHT / 2, 100 - 2*CAP_OFF, CAP_HEIGHT);
		
		String s = AM.getCaption();
		
		g2.setFont(new Font("Arial", Font.BOLD, CAP_HEIGHT).deriveFont((float) 0.52*CAP_HEIGHT));
		
		GraphicUtil.drawCenteredString(g2, 50, BORDER_LL, s);
	}
	
	private void drawStatBox(Graphics2D g2) {
		int left = 100 - OX - STATBOX_WIDTH;
		int bottom = STATBOX_HEIGHT + OY;
		
		g2.drawLine(left, OY,     left,     bottom);
		g2.drawLine(left, bottom, 100 - OX, bottom);
		
		int fh = STATBOX_HEIGHT / 2 - 1;
		g2.setFont(new Font("Helvetica", Font.PLAIN, fh));
		
		double centerX = left + 0.5 * STATBOX_WIDTH;
		
		if ( AM.isTWSC() ) {
			GraphicUtil.drawCenteredString(g2, centerX, bottom - 0.50 * STATBOX_HEIGHT, "TWSC");
		} else if ( AM.isAWSC() ) {
            GraphicUtil.drawCenteredString(g2, centerX, bottom - 0.50 * STATBOX_HEIGHT, "AWSC");
		} else {
			String los = String.format("%s(%s)", 
					AM.getLOS() == null ? "" : AM.getLOS(), 
					PM.getLOS() == null ? "" : PM.getLOS());
			String del = String.format("%s(%s)", 
					AM.getControlDelay() == null ? "" : AM.getControlDelay(), 
					PM.getControlDelay() == null ? "" : PM.getControlDelay());	
		
			GraphicUtil.drawCenteredString(g2, centerX, bottom - 0.75 * STATBOX_HEIGHT, los);
			GraphicUtil.drawCenteredString(g2, centerX, bottom - 0.25 * STATBOX_HEIGHT, del);
		}
	}
	
	private void drawNumber(Graphics2D g2) {
		int rad =4;
		
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.drawOval(CENTER_X-rad, CENTER_Y-rad, 2*rad, 2*rad);
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		
		g2.setFont(new Font("Arial", Font.PLAIN, 0).deriveFont(4.5f*rad / 3.0f));
		GraphicUtil.drawCenteredString(g2, CENTER_X, CENTER_Y, ""+AM.getNumber());
	}
	
	public String toString() {
		return AM.getCaption();
	}
	
	public static void lockTempTree() {
		tempTreeLocked = true;
	}
	
	public static void unlockTempTree() {
		tempTreeLocked = false;
	}
	
	public static PlanarSearchTree<IntersectionBlock> getTempTree() {
		return tempTree;
	}
	
	public static class TestPanel extends JPanel {
		private static final long serialVersionUID = 1L;
		private Block myBlock;
		
		public TestPanel(Block b) {
			myBlock = b;
		}
		
		@Override
		protected void paintComponent(Graphics g) {
			Graphics2D g2 = (Graphics2D) g;
			
			int minDim = getWidth(); //Math.min(getWidth(), getHeight());
			
			int transformedHeight = (int) myBlock.getPreferredHeight(minDim);
			
			if ( transformedHeight > getHeight() ) {
				double rat = (double) minDim / (double) transformedHeight ;
				minDim = (int) (getHeight() * rat);
			}
			
			BufferedImage img = myBlock.getImage(minDim * 2);
			
			Image scaledImg = img.getScaledInstance(img.getWidth() / 2, img.getHeight() / 2, BufferedImage.SCALE_SMOOTH);
			
//			int actHeight = img.getHeight();
//			
//			if ( actHeight > getHeight() ) {
//				rat *= (double) getHeight() / (double) actHeight;
//			}
			
			
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			
			g2.drawImage(scaledImg, 0, 0, (int) (scaledImg.getWidth(null)), (int) (scaledImg.getHeight(null)), null);
			
			try {
				ImageIO.write(img, "PNG", new File("output.png"));
			} catch (IOException e) {
				e.printStackTrace();
			}
		}
	}
	
	public static void main(String[] args) throws IOException {
		System.setProperty("sun.java2d.opengl","True");
		
		List<IntersectionSummary> amSects = SynchroParser.parseAll("Signalized.txt");
		List<IntersectionSummary> pmSects = SynchroParser.parseAll("Signalized.txt");
		
		JFrame frm = new JFrame("Foobar");
		frm.setSize(500, 500);
		frm.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frm.add(new TestPanel(new IntersectionBlock(amSects.get(2), pmSects.get(2))));
		frm.setVisible(true);
	}
}
