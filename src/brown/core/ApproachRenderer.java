package brown.core;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import brown.core.IntersectionSummary.Direction;
import brown.core.IntersectionSummary.Heading;
import brown.core.IntersectionSummary.Lane;
import brown.util.GraphicUtil;
import brown.util.Strings;

public class ApproachRenderer {
	private final IntersectionSummary AM;
	private final IntersectionSummary PM;
	
	private final Heading HEADING;

	/** If set, only lanes for the given direction will be rendered. */
	private final Direction DIRECTION;
	
	private final static int ARROW_LEN = 6;
	private final static int ARROW_HEAD_WIDTH = 2, ARROW_HEAD_LENGTH = 4;
	
	private final static int THRU_GAP = 2, TURN_GAP = 3;
	
	public ApproachRenderer(IntersectionSummary am, IntersectionSummary pm, Heading heading, Direction direction) {
		this.AM = am;
		this.PM = pm;
		this.HEADING = heading;
		this.DIRECTION = direction;
	}

	public ApproachRenderer(IntersectionSummary am, IntersectionSummary pm, Heading heading) {
		this(am, pm, heading, null);
	}

	/**
	 * Renders the approach on the provided graphics context with its rightmost 
	 * center coordinate at (x,y).
	 * 
	 * @param g2
	 * @param x
	 * @param y
	 */
	public void render(Graphics2D g2, int x, int y) {
	    this.render(g2, x, y, true, null);
    }

	/**
	 * Renders the approach on the provided graphics context with its rightmost
	 * center coordinate at (x,y).
	 *
	 * @param g2
	 * @param x
	 * @param y
	 * @param withText
	 */
	public void render(Graphics2D g2, int x, int y, boolean withText, Heading rotateTo) {
	    Heading heading = rotateTo == null ? HEADING : rotateTo;

		AffineTransform originalTransform = g2.getTransform();
		boolean rightAligned = (heading.equals(Heading.EAST) || heading.equals(Heading.NORTH));
		
		/* If it's north or south, we need to rotate the approach. */
		if ( heading.equals(Heading.NORTH) || heading.equals(Heading.SOUTH) ) {
			g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g2.rotate(Math.PI * -0.5);
			int tmp = y;
			y = x;
			x = -tmp;
		}

		g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS,
                RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g2.setFont(new Font("Arial", Font.PLAIN, 4).deriveFont(3.25f));

		boolean drawLeft = DIRECTION == null || DIRECTION.equals(Direction.LEFT);
		boolean drawThru = DIRECTION == null || DIRECTION.equals(Direction.THRU);
		boolean drawRight = DIRECTION == null || DIRECTION.equals(Direction.RIGHT);

		if ( rightAligned ) {
			if (shouldRenderLaneLabels(HEADING) && withText) {
				if (drawLeft)  GraphicUtil.drawRightString(g2, x - 2, y - 7, getLOSString(Direction.LEFT));
				if (drawThru)  GraphicUtil.drawRightString(g2, x+1,     y,     getLOSString(Direction.THRU));
				if (drawRight) GraphicUtil.drawRightString(g2, x - 2, y + 7, getLOSString(Direction.RIGHT));

				if (drawLeft)  GraphicUtil.drawRightString(g2, x - 18, y - 5, getVolumeString(Direction.LEFT));
				if (drawThru)  GraphicUtil.drawRightString(g2, x - 18, y,     getVolumeString(Direction.THRU));
				if (drawRight) GraphicUtil.drawRightString(g2, x - 18, y + 5, getVolumeString(Direction.RIGHT));
			}
			drawAllArrows(g2, x - 18, y, rightAligned);
		} else {
			if (shouldRenderLaneLabels(HEADING) && withText) {
				if (drawLeft)  GraphicUtil.drawLeftString(g2, x + 2, y + 7, getLOSString(Direction.LEFT));
				if (drawThru)  GraphicUtil.drawLeftString(g2, x - 1, y, getLOSString(Direction.THRU));
				if (drawRight) GraphicUtil.drawLeftString(g2, x + 2, y - 7, getLOSString(Direction.RIGHT));

				if (drawLeft)  GraphicUtil.drawLeftString(g2, x + 19, y + 5, getVolumeString(Direction.LEFT));
				if (drawThru)  GraphicUtil.drawLeftString(g2, x + 19, y, getVolumeString(Direction.THRU));
				if (drawRight) GraphicUtil.drawLeftString(g2, x + 19, y - 5, getVolumeString(Direction.RIGHT));
			}

			drawAllArrows(g2, x + 18, y, rightAligned);
		}
		
		
		
		g2.setTransform(originalTransform);
	}

	/**
	 * Should volume labels be rendered for the given heading of this approach?
	 *
	 * That is, if the volume and LOS labels will all be 0 for both AM and PM,
	 * we assume that they are not actually 0, but rather no data, and we will
	 * hide them accordingly.
	 *
	 * @param heading
	 * @return
	 */
	private boolean shouldRenderLaneLabels(Heading heading) {
		return !Arrays.stream(new IntersectionSummary[] { AM, PM })
				.allMatch(x -> x.isTWSC()
						? ( x.isZeroInAllDirections(heading, Strings.VOLUME_TWSC)
						    && x.isZeroInAllDirections(heading, Strings.LANE_GRP_LOS_TWSC) )
						: ( x.isZeroInAllDirections(heading, Strings.VOLUME)
						    && x.isZeroInAllDirections(heading, Strings.LANE_GRP_LOS) )
				);

	}

	private String getLaneConfig(Direction d) {
		String ret = AM.get(Strings.LANE_CONFIGURATIONS, Lane.get(HEADING, d));
		if ( ret == null )
			ret = AM.get("Number of Lanes", Lane.get(HEADING, d));
		return ret;
	}
	
	private void parseConfigStrings(int[] counts, boolean[] joined) {
		String sCenter = getLaneConfig(Direction.THRU);
		String sLeft = getLaneConfig(Direction.LEFT);
		String sRight = getLaneConfig(Direction.RIGHT);
		
		if ( counts.length != 3 || joined.length != 2 )
			throw new IllegalArgumentException();
		
		Pattern pattern = Pattern.compile("(<?)(\\d+?)(>?)");
		
		sLeft = (sLeft == null ? "0" : sLeft);
		sCenter = (sCenter == null ? "0" : sCenter);
		sRight = (sRight == null ? "0" : sRight);
		
		Matcher mCenter = pattern.matcher(sCenter);
		if ( !mCenter.matches() )
			throw new RuntimeException("Illegal thru lane configuration: " + sCenter);
		counts[1] = Integer.parseInt(mCenter.group(2));
		joined[0] = !mCenter.group(1).isEmpty();
		joined[1] = !mCenter.group(3).isEmpty();
		
		Matcher mLeft = pattern.matcher(sLeft);
		if ( !mLeft.matches() )
			throw new RuntimeException("Illegal left lane configuration: " + sLeft);
		counts[0] = Integer.parseInt(mLeft.group(2));
		Matcher mRight = pattern.matcher(sRight);
		if ( !mRight.matches() )
			throw new RuntimeException("Illegal right lane configuration: " + sRight);
		counts[2] = Integer.parseInt(mRight.group(2));
		
		if ( joined[0] ) counts[0] ++;
		if ( joined[1] ) counts[2] ++;
		
		if ( !mLeft.group(3).isEmpty() ) {
			counts[2] ++;
			joined[0] = true;
			joined[1] = true;
		}
		
		if ( !mRight.group(3).isEmpty() ) {
			counts[0] ++;
			joined[0] = true;
			joined[1] = true;
		}
		
        /* I do not remember what "weirdness" this is fixing, but it's causing a bug.
		 * SEE LVAM-24
		 *
		 * Leaving commented-out for now in case it needs to be restored.
		 */

        /*
		// Special cases for weirdness with unsignalized intersections
		if ( counts[0] == 0 && !getVolumeString(Direction.LEFT).isEmpty() ) {
			counts[0] = 1;
			joined[0] = true;
		}
		if ( counts[2] == 0 && !getVolumeString(Direction.RIGHT).isEmpty() ) {
			counts[2] = 1;
			joined[1] = true;
		}
		*/
	}
	
	public void drawAllArrows(Graphics2D g2, int x, int y, boolean rightAligned) {
	    int offset = 0;
		int[] laneCounts = new int[3];
		boolean[] joinedLanes = new boolean[2];
		parseConfigStrings(laneCounts, joinedLanes);
		
		int leftDir = (rightAligned ? -1 : 1);

		int centerWidth = 0;
		int startY = y;

		if (DIRECTION == null || DIRECTION.equals(Direction.THRU)) {
			centerWidth = (laneCounts[1] - 1) * THRU_GAP;
			if ( laneCounts[1] == 0 ) centerWidth = 0;
			startY = y - centerWidth / 2;

			for ( int i = 0; i < laneCounts[1]; i ++ ) {
				drawStraightArrow(g2, x, startY + i * THRU_GAP, rightAligned);
			}
		}

		// Draw left arrows
        if (DIRECTION == null || DIRECTION.equals(Direction.LEFT)) {
			offset = TURN_GAP * leftDir;
			startY = y + leftDir * centerWidth / 2;
			if ( !joinedLanes[0] )
				startY += THRU_GAP * leftDir;
			for ( int i = 0; i < laneCounts[0]; i ++ ) {
				drawLeftArrow(g2, x, startY + i * offset, rightAligned);
			}
		}

		// Draw right arrows
		if (DIRECTION == null || DIRECTION.equals(Direction.RIGHT)) {
			offset = TURN_GAP * -leftDir;
			startY = y + -leftDir * centerWidth / 2;
			if ( !joinedLanes[1] )
				startY += THRU_GAP * -leftDir;
			for ( int i = 0; i < laneCounts[2]; i ++ ) {
				drawRightArrow(g2, x, startY + i * offset, rightAligned);
			}

		}
	}
	
	private void drawStraightArrow(Graphics2D g2, int x, int y, boolean rightAligned ) {
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.drawLine(x, y, x + (rightAligned?1:-1)*ARROW_LEN, y);
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
		drawArrowHead(g2, x + (rightAligned?1:-1)*ARROW_LEN, y, rightAligned ? 0 : Math.PI);
	}
	
	private double drawCurve(Graphics2D g2, Point start, Point end, boolean left, boolean rightAligned) {
		double curve = 0.04; //0.06;
		
		double lengthx = end.x - start.x;
        double lengthy = end.y - start.y;
        double centerx = ((double) (start.x + end.x)) / 2.0;
        double centery = ((double) (start.y + end.y)) / 2.0;

        double length = Math.sqrt(lengthx * lengthx + lengthy * lengthy);
        double factorx = length == 0.0 ? 0.0 : lengthx / length;
        double factory = length == 0.0 ? 0.0 : lengthy / length;
        
        Point2D.Double control = new Point2D.Double();
        int HEIGHT = 30;
        
        control.x = (centerx + curve * HEIGHT * factorx);
        control.y = (centery - curve * HEIGHT * factory);
        
        Path2D path = new Path2D.Double();
        path.moveTo(start.x, start.y);
        path.quadTo(control.x, control.y, end.x, end.y);
        
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.draw(path);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        return 3.0 * Math.PI / 2.0 - 
        	Math.atan((double) (control.x - end.x)  / (double) (control.y - end.y));
	}
	
	private void drawCurvedArrow(Graphics2D g2, int x, int y, boolean left, boolean rightAligned) {
		Point curveStart = new Point(x, y);
		Point curveEnd = new Point(x + (rightAligned?1:-1)*(ARROW_LEN - 1), y + (left?1:-1)*(rightAligned?-1:1)*2);
		double theta = drawCurve(g2, curveStart, curveEnd, left, rightAligned);
        drawArrowHead(g2, curveEnd.x, curveEnd.y, theta + (left==rightAligned?0:Math.PI));
	}
	
	private void drawLeftArrow(Graphics2D g2, int x, int y, boolean rightAligned) {
		drawCurvedArrow(g2, x, y, true, rightAligned);
	}
	
	private void drawRightArrow(Graphics2D g2, int x, int y, boolean rightAligned) {
		drawCurvedArrow(g2, x, y, false, rightAligned);
	}
	
	private void drawArrowHead(Graphics2D g2, int x, int y, double theta) {
		AffineTransform oldTrans = g2.getTransform();
		
		g2.rotate(theta, x, y);
		
		Path2D path = new Path2D.Double();
		
		path.moveTo(x + ARROW_HEAD_LENGTH, y);
		path.lineTo(x , y - ARROW_HEAD_WIDTH / 2);
		path.lineTo(x, y + ARROW_HEAD_WIDTH / 2);
		path.closePath();
		
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.fill(path);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
		g2.setTransform(oldTrans);
	}
	
	private String getVolumeString(Direction d) {
		String am = AM.get(Strings.VOLUME, Lane.get(HEADING, d));
		String pm = PM.get(Strings.VOLUME, Lane.get(HEADING, d));
		
		if ( am == null) 
			am = AM.get(Strings.VOLUME_TWSC, Lane.get(HEADING, d));
		if ( pm == null) 
			pm = PM.get(Strings.VOLUME_TWSC, Lane.get(HEADING, d));
		
		if ( am == null && pm == null )
			return "";
		
		am = (am == null) ? "" : am;
		pm = (pm == null) ? "" : pm;
		
		return String.format("%s(%s)", am, pm);
	}
	
	private String getLOSString(Direction d) {
		String am = AM.get(Strings.LANE_GRP_LOS, Lane.get(HEADING, d));
		String pm = PM.get(Strings.LANE_GRP_LOS, Lane.get(HEADING, d));

		if ( am == null )
			am = AM.get(Strings.LANE_GRP_LOS_TWSC, Lane.get(HEADING, d));
		if ( pm == null )
			pm = PM.get(Strings.LANE_GRP_LOS_TWSC, Lane.get(HEADING, d));
		
		if ( am == null && pm == null )
			return "";
		
		am = (am == null) ? "" : am;
		pm = (pm == null) ? "" : pm;
		
		return String.format("%s(%s)", am, pm);
	}
	
}
