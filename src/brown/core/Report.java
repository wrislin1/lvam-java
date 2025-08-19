package brown.core;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serializable;
import java.util.*;
import java.util.AbstractMap.SimpleEntry;

import javax.imageio.ImageIO;
import javax.swing.JFrame;

import brown.core.IntersectionBlock.TestPanel;
import brown.util.GraphicUtil;
import brown.util.Keyfile;

public class Report extends Block implements Serializable {
	/** Serial version. */
	private static final long serialVersionUID = -8002783858899494406L;
	
	/** List of columns (ordered from left to right) to display. */
	private final LinkedList<Column> columns = new LinkedList<Column>();

	private String overviewImage = "";
	private transient BufferedImage overviewImageCache = null;
	private transient Image scaledOverviewImageCache = null;
	
	private transient String titleFont = "Trebuchet MS";
	
	private final transient int VIRT_HEIGHT = 850;
	private final transient int VIRT_WIDTH = 1400;
	private final transient int COL_WIDTH = 195;
	private final transient int COL_GAP = 10;
	private final transient int COL_START = 85;
	
	private final transient int MAX_IMG_WIDTH = 690;
	private final transient int MAX_IMG_HEIGHT = 840;
	
	private String title = "Untitled";
	private String subtitle = "";
	private String subtitle2 = "LOS / Volume Analysis Map";

	@Override
	public double getPreferredHeight(double width) {
		return width * VIRT_HEIGHT / VIRT_WIDTH;
	}

	public double getPreferredWidth(double height) {
		return height * VIRT_WIDTH / VIRT_HEIGHT;
	}

	@Override
	public void render(Graphics2D g2, int x, int y, int width) {
		AffineTransform origTransform = applyTransform(g2, x, y, 
				width / (double) VIRT_WIDTH, 
				getPreferredHeight(width) / (double) VIRT_HEIGHT);

		g2.setColor(Color.WHITE);
		g2.fillRect(0, 0, VIRT_WIDTH, VIRT_HEIGHT);
		
		g2.setColor(Color.BLACK);
		
		drawBorder(g2);
		
		drawColumns(g2);
		
		drawOverviewImage(g2);
		
		drawAmPm(g2);
		
//		drawCompany(g2);
		
		drawTitle(g2);
		
		g2.setTransform(origTransform);
	}
	
	public LinkedList<Column> getColumns() {
		return columns;
	}
	
	public void writeToFile(File f) throws IOException {
		FileOutputStream fos = new FileOutputStream(f);
		ObjectOutputStream oos = new ObjectOutputStream(fos);
		try {
			oos.writeObject(this);
		} finally {
			oos.close();
		}
	}
	
	public static Report readFromFile(File f) throws IOException, ClassNotFoundException {
		FileInputStream fis = new FileInputStream(f);
		ObjectInputStream ois = new ObjectInputStream(fis);
		try {
			return (Report) ois.readObject();
		} finally {
			ois.close();
		}
	}
	
	private void drawBorder(Graphics2D g2) {
		g2.drawLine(              1,               1, VIRT_WIDTH - 1,               1);
		g2.drawLine(              1,               1,              1, VIRT_HEIGHT - 1);
		g2.drawLine(VIRT_WIDTH  - 1,               1, VIRT_WIDTH - 1, VIRT_HEIGHT - 1);
		g2.drawLine(              1, VIRT_HEIGHT - 1, VIRT_WIDTH - 1, VIRT_HEIGHT - 1);
	}
	
	private void drawColumns(Graphics2D g2) {
		int curX = VIRT_WIDTH - COL_START;
		
		ListIterator<Column> iter = getColumns().listIterator(getColumns().size());
		
		while ( iter.hasPrevious() ) {
			Column c = iter.previous();
			int y = VIRT_HEIGHT / 2 - (int) c.getPreferredHeight(COL_WIDTH) / 2 + 3;
			c.render(g2, curX - COL_WIDTH, y, COL_WIDTH);
			curX -= COL_WIDTH;
			curX -= COL_GAP;
		}
	}
	
	private void drawOverviewImage(Graphics2D g2) {
		BufferedImage img = loadOverviewImage();
		
		if ( img == null )
			return;
		
		int colCount = getColumns().size();
		int tmpMaxWidth = VIRT_WIDTH - COL_START - colCount * COL_GAP - colCount * COL_WIDTH - 10; 
		
		if ( tmpMaxWidth >= MAX_IMG_WIDTH )
			tmpMaxWidth = MAX_IMG_WIDTH;
		
		Rectangle2D toScale = new Rectangle2D.Double(0, 0, img.getWidth(), img.getHeight());
		Rectangle2D region = new Rectangle2D.Double(10, 10, tmpMaxWidth, MAX_IMG_HEIGHT);
		
		Rectangle2D scaledRect = GraphicUtil.getScaledCenteredRect(toScale, region);
				
		Image scaledImg = getScaledOverviewImage(img, (int)scaledRect.getWidth(), (int)scaledRect.getHeight()); 
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.drawImage(scaledImg, (int)scaledRect.getMinX(), (int)scaledRect.getMinY(), null);
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
	}
	
	private Image getScaledOverviewImage(BufferedImage img, int renderWidth, int renderHeight) {
		if ( scaledOverviewImageCache == null 
				|| scaledOverviewImageCache.getWidth(null) != renderWidth
				|| scaledOverviewImageCache.getWidth(null) != renderHeight) {
			scaledOverviewImageCache = img.getScaledInstance(renderWidth, renderHeight, 
											BufferedImage.SCALE_SMOOTH);
		}
		return scaledOverviewImageCache;
	}
	
	private void drawAmPm(Graphics2D g2) {
		g2.setFont(new Font("Arial", Font.BOLD, 8));
		GraphicUtil.drawRightString(g2, VIRT_WIDTH - 25, VIRT_HEIGHT - 20, "AM(PM)");
	}
	
	private void drawCompany(Graphics2D g2) {
		g2.setFont(new Font("Arial", Font.BOLD, 8));
		GraphicUtil.drawCenteredString(g2, VIRT_WIDTH  / 2, VIRT_HEIGHT - 20, 
				"Prepared by " + Keyfile.getCompanyName());
	}
	
	private void drawTitle(Graphics2D g2) {
		AffineTransform origTransform = g2.getTransform();
		
		g2.rotate(Math.PI * -0.5);
		
//		String fonts[] = 
//		      GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
//
//		    for ( int i = 0; i < fonts.length; i++ )
//		    {
//		      System.out.println(fonts[i]);
//		    }
		
		g2.setFont(new Font(titleFont, Font.ITALIC | Font.BOLD, 20));
		    
		GraphicUtil.drawCenteredString(g2, -VIRT_HEIGHT / 2, VIRT_WIDTH - 55, getTitle());
		
		g2.setFont(new Font("Arial", Font.PLAIN, 18));
		
		GraphicUtil.drawCenteredString(g2, -VIRT_HEIGHT / 2, VIRT_WIDTH - 35, getSubtitle());
		
		GraphicUtil.drawCenteredString(g2, -VIRT_HEIGHT / 2, VIRT_WIDTH - 15, getSubtitle2());
		
		g2.setTransform(origTransform);
	}
	
	private BufferedImage loadOverviewImage() {
		if ( overviewImage == null || overviewImage.isEmpty() )
			return null;
		
		if ( overviewImageCache == null ) {
			scaledOverviewImageCache = null;
			try {
				overviewImageCache = ImageIO.read(new File(overviewImage));
			} catch (IOException e) {
				overviewImageCache = new BufferedImage(100, 100, BufferedImage.TYPE_3BYTE_BGR);
				throw new RuntimeException(e);
			}
		}
		
		return overviewImageCache;
	}
	
	public void clearImageCache() {
		overviewImageCache = null;
		scaledOverviewImageCache = null;
	}
	
	public void setOverviewImage(String s) {
		clearImageCache();
		overviewImage = s;
	}
	
	public String getOverviewImage() { 
		return overviewImage;
	}
	
	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public String getSubtitle() {
		return subtitle;
	}

	public void setSubtitle(String subtitle) {
		this.subtitle = subtitle;
	}

	public String getSubtitle2() {
		return subtitle2;
	}

	public void setSubtitle2(String subtitle2) {
		this.subtitle2 = subtitle2;
	}



	public static class Column extends Block implements Serializable {
		/** Serial version. */
		private static final long serialVersionUID = -8494941630273701503L;
		
		/** Title of the column. */
		private String title = "";
		
		/** Subtitle of the column. */
		private String subtitle = "";
		
		/** File containing AM data. */
		private String amFile = "";
		
		/** File containing PM data. */
		private String pmFile = "";

		/** Cache of AM summaries. */
		private transient List<IntersectionSummary> amSummaries = null;
		/** Cache of PM sumamries. */
		private transient List<IntersectionSummary> pmSummaries = null;

		/** Intersection indices (NOT NUMBERS) to display. */
//		private final LinkedList<Integer> intersections = new LinkedList<Integer>();

		private final ArrayList<SimpleEntry<Integer, Boolean>> intersections 
			= new ArrayList<SimpleEntry<Integer, Boolean>>();
		
		/** Vertical gap between intersection diagrams. */
		private final transient int VGAP = 1;
		private final transient int VIRT_WIDTH = 96;
		private final transient int VIRT_HEIGHT = 425;
		
		@Override
		public void render(Graphics2D g2, int x, int y, int width) {
			AffineTransform origTransform = applyTransform(g2, x, y, 
					width / (double) VIRT_WIDTH, 
					getPreferredHeight(width) / (double) VIRT_HEIGHT);

			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			
			g2.setColor(Color.BLACK);
			
			g2.setFont(new Font("Arial", Font.BOLD, 5));
			
			GraphicUtil.drawCenteredString(g2, VIRT_WIDTH / 2, 5, getTitle());
			GraphicUtil.drawCenteredString(g2, VIRT_WIDTH / 2, 12, getSubtitle());
			
			
			int curY = 16;
			for ( SimpleEntry<Integer, Boolean> e : intersections ) {
				if ( e.getValue() ) {
					renderIntersection(e.getKey(), g2, 1, curY, 100);
					curY += 100 + VGAP;
				}
			}
			
			g2.setTransform(origTransform);
		}
		
		@Override
		public double getPreferredHeight(double width) {
			return width * VIRT_HEIGHT / VIRT_WIDTH;
		}
		
		public void rebuildDefaultIntersectionList() throws IOException {
			intersections.clear();
			
			if ( !new File(amFile).exists() || !new File(pmFile).exists() )
				return;
			
			if ( getAMSummaries().size() != getPMSummaries().size() )
				throw new RuntimeException("AM and PM files have different number of intersections.");
			
			for ( int i = 0; i < getAMSummaries().size(); i ++ ) {
				if ( !getAMSummaries().get(i).getCaption().equals(getPMSummaries().get(i).getCaption()) )
					throw new RuntimeException("Intersection mismatch between AM and PM files: '" +
							getAMSummaries().get(i).getCaption() + "' vs '" +
							getPMSummaries().get(i).getCaption() + "'.");
				intersections.add(new SimpleEntry<Integer, Boolean>(i, true));
			}
		}

		public List<IntersectionSummary> getAMSummaries() {
			if (amSummaries == null) {
				try {
					amSummaries = Collections.unmodifiableList(SynchroParser.parseAll(amFile));
				} catch (IOException e) {
					throw new RuntimeException(e);
				}
			}
			return amSummaries;
		}
		
		public List<IntersectionSummary> getPMSummaries() {
			if (pmSummaries == null) {
				try {
					pmSummaries = Collections.unmodifiableList(SynchroParser.parseAll(pmFile));
				} catch (IOException e) {
					throw new RuntimeException(e);
				}
			}
			return pmSummaries;
		}

		private IntersectionSummary getAMSummary(int n) throws IOException {
			return getAMSummaries().get(n);
		}
		
		private IntersectionSummary getPMSummary(int n) throws IOException {
			return getPMSummaries().get(n);
		}
		
		private void renderIntersection(int n, Graphics2D g2, int x, int y, int width) {
			IntersectionBlock block;
			try {
				block = new IntersectionBlock(getAMSummary(n), getPMSummary(n));
				block.render(g2, x, y, width);
			} catch (IOException e) {
				throw new RuntimeException(e);
			}
		}
		
		public String getTitle() {
			return title;
		}

		public void setTitle(String title) {
			this.title = title;
		}

		public String getSubtitle() {
			return subtitle;
		}

		public void setSubtitle(String subtitle) {
			this.subtitle = subtitle;
		}

		public String getAmFile() {
			return amFile;
		}

		public void setAmFile(String amFile) {
			this.amFile = amFile;
		}

		public String getPmFile() {
			return pmFile;
		}

		public void setPmFile(String pmFile) {
			this.pmFile = pmFile;
		}

		public ArrayList<SimpleEntry<Integer, Boolean>> getIntersections() {
			return intersections;
		}
	}
	
	public static void main(String[] args) throws Exception {
		System.setProperty("sun.java2d.opengl","True");
		
		Column col1 = new Column();
		col1.setAmFile("Signalized.txt");
		col1.setPmFile("Signalized.txt");
		col1.setTitle("2015 BUILD Condition");
		col1.setSubtitle("(Signalized)");
		col1.rebuildDefaultIntersectionList();
		col1.getIntersections().get(4).setValue(false);
		
		Column col2 = new Column();
		col2.setAmFile("Unsignalized.txt");
		col2.setPmFile("Unsignalized.txt");
		col2.setTitle("2015 BUILD Condition");
		col2.setSubtitle("(Unsignalized)");
		col2.rebuildDefaultIntersectionList();
		
		
		Report r = new Report();
		r.getColumns().add(col2);
		r.getColumns().add(col1);
		r.getColumns().add(col1);
		
		r.setOverviewImage("Overview.png");
		
		JFrame frm = new JFrame("Foobar");
		frm.setSize(1400, 1000);
		frm.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		
		frm.add(new TestPanel(r));
		
		frm.setVisible(true);
		
	}
}
