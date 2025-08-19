package brown.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import brown.core.SynchroParser.Row;
import brown.util.Strings;

public class IntersectionSummary {
	private String caption;
	
	private String controlDelay;
	
	private String levelOfService;
	
	private boolean twsc = false;

	private boolean awsc = false;
	
	private int columns = 0;
	
	private HashMap<String, ArrayList<String>> rows = 
		new HashMap<String, ArrayList<String>>();
	
	public static enum Heading {
		NORTH, SOUTH, EAST, WEST
	}
	
	public static enum Direction {
		LEFT, THRU, RIGHT
	}
	
	public static enum Lane {
		EBL(Heading.EAST, Direction.LEFT),
		EBT(Heading.EAST, Direction.THRU),
		EBR(Heading.EAST, Direction.RIGHT),

		WBL(Heading.WEST, Direction.LEFT),
		WBT(Heading.WEST, Direction.THRU),
		WBR(Heading.WEST, Direction.RIGHT),

		NBL(Heading.NORTH, Direction.LEFT),
		NBT(Heading.NORTH, Direction.THRU),
		NBR(Heading.NORTH, Direction.RIGHT),

		SBL(Heading.SOUTH, Direction.LEFT),
		SBT(Heading.SOUTH, Direction.THRU),
		SBR(Heading.SOUTH, Direction.RIGHT);

		public final Heading HEADING;
		public final Direction DIRECTION;

		Lane(Heading h, Direction d) {
			HEADING = h;
			DIRECTION = d;
		}


		public static Lane get(Heading h, Direction d) {
			switch (h) {
			case NORTH:
				switch (d) {
				case LEFT:
					return NBL;
				case THRU:
					return NBT;
				case RIGHT:
					return NBR;
				}
			case SOUTH:
				switch (d) {
				case LEFT:
					return SBL;
				case THRU:
					return SBT;
				case RIGHT:
					return SBR;
				}
			case EAST:
				switch (d) {
				case LEFT:
					return EBL;
				case THRU:
					return EBT;
				case RIGHT:
					return EBR;
				}
			case WEST:
				switch (d) {
				case LEFT:
					return WBL;
				case THRU:
					return WBT;
				case RIGHT:
					return WBR;
				}
			}
			throw new RuntimeException("Incomplete implementation!");
		}
	}
	
	private HashMap<Lane, Integer> colIndex = new HashMap<Lane, Integer>();
	
	public void addRow(Row r) {
		addRow(r.KEY, r.VALUES);
	}
	
	public void addRow(String key, ArrayList<String> values) {
		/* Index directions. */
		if ( key.equals("Movement") ) {
			orthoganalizeLaneBounds(values);

			int i = 0;
			for ( String s : values ) {
				colIndex.put(s == null ? null : Lane.valueOf(s), i++);
			}
			columns = i;
			return;
		}

		rows.put(key, values);
	}

	/**
	 * Takes an intersection "Movement" summary that might contain non-orthogonal
     * lanes (e.g., a southwest or northeast lane) and attempts to "rotate" these
	 * non-orthogonal lanes into a nearby available orthogonal slot (i.e., north,
	 * west, south, or east).
     *
     * That is, a southeast-bound lane may be converted to either a southbound
	 * lane or an eastbound lane depending upon whether there is already a
	 * southbound or eastbound lane for this intersection. In the event that,
	 * for example, an intersection an eastbound lane, a southbound lane, and a
	 * southeast-bound lane, then an error will be thrown.
	 *
	 * The passed-in list will be modified in place (by reference).
	 *
	 * @param lanes A list of lane descriptors (e.g., "NBL", "SET", etc.) to normalize
	 */
	private void orthoganalizeLaneBounds(ArrayList<String> lanes) {
		boolean hasNorthBound = false,
				hasSouthBound = false,
				hasEastBound = false,
				hasWestBound = false,
				needsCorrection = false;

		String nonOrthPattern =  "^(NE|NW|SE|SW).*";

		// Loop through lanes to determine if it has a northbound, southbond, etc.
		for (String lane : lanes) {
		    if (lane == null) continue;

		    if (lane.matches(nonOrthPattern)) needsCorrection = true;

		    if (lane.substring(0, 2).equals("NB")) hasNorthBound = true;
			if (lane.substring(0, 2).equals("SB")) hasSouthBound = true;
			if (lane.substring(0, 2).equals("EB")) hasEastBound = true;
			if (lane.substring(0, 2).equals("WB")) hasWestBound = true;
		}

		// Nothing to do
		if (!needsCorrection) return;

		// Loop through lanes again to correct the non-orthogonal ones
		for (int i = 0; i < lanes.size(); i ++) {
		    String lane = lanes.get(i);
			if (lane == null) continue;

			String laneHeading = lane.substring(0, 2);
			String laneDirection = lane.substring(2);

			// Is it a lane that needs correcting?
			if (lane.matches(nonOrthPattern)) {

				// Move it into an available slot. E.g., Northwest can become
				// either north or west, depending upon which is available.
			    if (laneHeading.contains("N") && !hasNorthBound) {
			    	lanes.set(i, "NB" + laneDirection);
				} else if (laneHeading.contains("S") && !hasSouthBound) {
					lanes.set(i, "SB" + laneDirection);
				} else if (laneHeading.contains("E") && !hasEastBound) {
			    	lanes.set(i, "EB" + laneDirection);
				} else if (laneHeading.contains("W") && !hasWestBound) {
					lanes.set(i, "WB" + laneDirection);
				} else {
			    	throw new RuntimeException("Unable to find orthogonal representation of intersection. Maybe this is a five-point (or more) intersection?");
				}
			}

		}
	}
	
	private int getCorrSignColumn(ArrayList<String> header, int i) {
		String lane = header.get(i);
		
		Pattern p = Pattern.compile("(.)BLn(\\d)");
		Matcher m = p.matcher(lane.trim());
		
		if ( !m.matches() ) {
			return colIndex.get(Lane.valueOf(lane));
		}
		
		String sHeading = m.group(1);
		Heading h = null;
		switch ( sHeading.charAt(0) ) {
		case 'N':
			h = Heading.NORTH; 
			break;
		case 'E':
			h = Heading.EAST;
			break;
		case 'S':
			h = Heading.SOUTH;
			break;
		case 'W':
			h = Heading.WEST;
			break;
		default:
			throw new RuntimeException("Unknown lane designation: " + lane);
		}
		
		int ln = Integer.parseInt(m.group(2));
		
		for ( Direction d : Direction.values() ) {
			String tmp = get(Strings.LANE_CONFIGURATIONS, Lane.get(h, d));

			if (tmp != null) {
				tmp = tmp.replaceAll(">", "").replaceAll("<", "");
			}

			if ( tmp != null && tmp.charAt(0) != '0' )
				ln --;
			if ( ln <= 0 )
				return colIndex.get(Lane.get(h, d));
		}
		
		throw new RuntimeException("Unknown lane designation: " + lane);
	}
	
	public void addUnsignalizedRow(Row header, Row row) {
		addUnsignalizedRow(header.VALUES, row.KEY, row.VALUES);
	}
	
	public void addUnsignalizedRow(ArrayList<String> header, String key, ArrayList<String> values) {
		ArrayList<String> row = new ArrayList<String>(columns);
		
		for ( int i = 0; i < columns; i ++ )
			row.add(null);
		
		int i = 0;
		for ( String s : values ) {
			if ( s != null && !s.equals("-") ) {
				row.set(getCorrSignColumn(header, i), s);
			}
			i ++;
		}
		
		addRow(key, row);
	}
	
	public String get(String key, Lane lane) {
		if ( colIndex.isEmpty() )
			return null;
		
		Integer idx = colIndex.get(lane);
		
		if ( idx == null )
			return null;
		
		ArrayList<String> al = rows.get(key);

		if ( al != null && idx < al.size() )
			return al.get(idx);
		else 
			return null;
	}

	/**
	 * Is the value of `key` zero or null in all directions for the given
	 * heading?
	 *
	 * @param heading
	 * @param key
	 * @return
	 */
	public boolean isZeroInAllDirections(Heading heading, String key) {
		return Arrays.stream(Direction.values())
				.map(direction -> Lane.get(heading, direction))
				.map(lane -> get(key, lane))
				.allMatch(val -> val == null || val.replaceAll("0", "").trim().length() == 0);
	}
	
	public String getCaption() {
		return caption;
	}
	
	public void setCaption(String s) {
		/* Filter out date from caption. */
		Pattern p = Pattern.compile("^(.*)\t.*");
		Matcher m = p.matcher(s);
		
		if ( m.matches() ) {
			this.caption = m.group(1);
		} else {
			this.caption = s;
		}
	}
	
	public int getNumber() {
		Pattern p = Pattern.compile("^(\\d*):.*");
		Matcher m = p.matcher(caption);
		
		if ( !m.matches() ) {
			System.err.printf("Caption \'%s\' incorrectly formatted.", caption);
			throw new RuntimeException(String.format("Caption \'%s\' incorrectly formatted.", caption));
		}
			
		return Integer.parseInt(m.group(1));
	}
	
	public void setControlDelay(String s) {
		this.controlDelay = s;
	}
	
	public String getControlDelay() {
		return controlDelay;
	}
	
	public void setLOS(String s) {
		this.levelOfService = s;
	}
	
	public String getLOS() {
		return this.levelOfService;
	}
	
	public boolean isTWSC() {
		return twsc;
	}
	
	public void setTWSC(boolean v) {
		twsc = v;
	}

	/**
	 * Indicate whether this is an All-Way Stop-Controlled (AWSC) intersection.
	 *
	 * @param v
	 */
	public void setAWSC(boolean v) {
		awsc = v;
	}

	/**
	 * Is this an All-Way Stop-Controlled (AWSC) intersection?
	 *
	 * @return
	 */
	public boolean isAWSC() {
	    return awsc;
	}
}
