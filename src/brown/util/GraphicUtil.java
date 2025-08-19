package brown.util;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.Rectangle2D;

public final class GraphicUtil {
	public static Rectangle2D getScaledCenteredRect(Rectangle2D toScale, Rectangle2D region) {
		double hwRatio = toScale.getHeight() / toScale.getWidth();
		
		double scaledHeight = hwRatio * region.getWidth();
		
		if ( scaledHeight > region.getHeight() ) {
			double whRatio = toScale.getWidth() / toScale.getHeight();
			double scaledWidth = region.getHeight() * whRatio;
			
			double x = region.getMinX() + region.getWidth() * 0.5 - scaledWidth * 0.5;
			
			return new Rectangle2D.Double(x, region.getMinY(), scaledWidth, region.getHeight());
		} else {
			double y = region.getMinY() + region.getHeight() * 0.5 - scaledHeight * 0.5;
			return new Rectangle2D.Double(region.getMinX(), y, region.getWidth(), scaledHeight);
		}
	}
	
	/** 
	 * Draws a string centered at the coordinates (x, y).
	 *  
	 * @param g2
	 * @param x
	 * @param y
	 * @param s
	 */
	public static void drawCenteredString(Graphics2D g2, double x, double y, String s) {
		if ( s.isEmpty() )
			return;
		
		Rectangle2D rect = g2.getFontMetrics().getStringBounds(s, g2);
		
		double fx = x - 0.5 * rect.getWidth();
		double fy = getCenterY(g2, y, s);
		
		drawString(g2, s, fx, fy);
	}
	
	public static void drawLeftString(Graphics2D g2, double x, double y, String s) {
		if ( s.isEmpty() )
			return;
		
		double fx = x;
		double fy = getCenterY(g2, y, s);
		
		drawString(g2, s, fx, fy);
	}
	
	public static void drawRightString(Graphics2D g2, double x, double y, String s) {
		if ( s.isEmpty() )
			return;
		
		Rectangle2D rect = g2.getFontMetrics().getStringBounds(s, g2);
		
		double fx = x - rect.getWidth();
		double fy = getCenterY(g2, y, s);
		
		drawString(g2, s, fx, fy);
	}
	
	private static void enableHints(Graphics2D g2) {
		g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
//		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
	}
	
	private static void disableHints(Graphics2D g2) {
		g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_OFF);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
//		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
	}
	
	private static void drawString(Graphics2D g2, String s, double fx, double fy) {
		enableHints(g2);
		g2.drawString(s, (float) fx, (float) fy);
		disableHints(g2);
	}
	
	
	private static double getCenterY(Graphics2D g2, double y, String s) {
//		Font font = g2.getFont();
//		FontRenderContext renderContext = g2.getFontRenderContext();
//		GlyphVector glyphVector = font.createGlyphVector(renderContext, s);
//		Rectangle visualBounds = glyphVector.getVisualBounds().getBounds();
//		return y - 0.5*visualBounds.getHeight() - visualBounds.y;
		
		
		FontRenderContext frc = g2.getFontRenderContext();
		Font font = g2.getFont();
		
		TextLayout layout = new TextLayout(s, font, frc);
		Rectangle2D bounds = layout.getBounds(); //getOutline(null).getBounds2D();
		
		return y + bounds.getHeight() / 2.0;
		
		
//		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
//		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
//		g2.drawString(s, (float) fx, (float) fy);
////		layout.draw(g2, (float) fx, (float) fy);
//		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
//		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
	}
}
