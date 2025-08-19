package brown.core;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import brown.core.IntersectionSummary.Lane;
import brown.util.Strings;

public class SynchroParser {
	private static HashMap<File, ArrayList<IntersectionSummary>> parserCache 
		= new HashMap<File, ArrayList<IntersectionSummary>>();
	
	
	public static List<IntersectionSummary> parseAll(String fname) throws IOException {
		return parseAll(new File(fname));
	}
	
	public static List<IntersectionSummary> parseAll(File f) throws IOException {
		ArrayList<IntersectionSummary> ret = parserCache.get(f);
			
		if ( ret == null ) {
			/* Cache miss. */
			BufferedReader br = new BufferedReader(new FileReader(f));
			IntersectionSummary tmp = null;
			
			ret = new ArrayList<IntersectionSummary>();
	
			while ( (tmp = parseSingle(br)) != null )
				ret.add(tmp);
			
			parserCache.put(f, ret);
		}
		
		return ret;
	}

	public static void flushCache() {
		parserCache.clear();
	}
	
	private static IntersectionSummary parseSingle(BufferedReader br) throws IOException {
		IntersectionSummary ret = new IntersectionSummary();
		String tmp;
		
		/* Skip report title, and return null if end of file reached. */
		if ( br.readLine() == null )
			return null; 
		
		/* Set intersection title. */
		ret.setCaption(br.readLine());
		
		/* Skip to end of frame or start of data. */
		while ( !endOfFrame(tmp = br.readLine()) && !tmp.startsWith("Movement") );
		
		/* If we've reached the end of the frame already, we're done. */
		if ( endOfFrame(tmp) )
			return ret;
		
		/* Add the Movement row. */
		ret.addRow(parseRow(tmp));
		
		/* Read until we hit a blank line or end of frame. */
		while ( (tmp = br.readLine()).trim().length() != 0 && !endOfFrame(tmp) ) {
			ret.addRow(parseRow(tmp));
		}
		
		/* Skip to Intersection Summary or TWSC info */
		while ( !endOfFrame(tmp = br.readLine()) 
				&& !tmp.startsWith(Strings.INTERSECTION_SUMMARY) 
				&& !tmp.startsWith(Strings.TWSC_START_LANE_DETAILS)
				&& !tmp.startsWith(Strings.AWSC_START_LANE_DETAILS) );
		
		/* If we've reached the end of the frame already, we're done. */
		if ( endOfFrame(tmp) )
			return ret;
		
		/* We have TWSC information. */
		if ( tmp.startsWith(Strings.TWSC_START_LANE_DETAILS)
				|| tmp.startsWith(Strings.AWSC_START_LANE_DETAILS) ) {
			Row headerRow = parseRow(tmp);

			if ( tmp.startsWith(Strings.TWSC_START_LANE_DETAILS) ) ret.setTWSC(true);
			else ret.setAWSC(true);

			while ( (tmp = br.readLine()).trim().length() != 0 && !endOfFrame(tmp) ) {
				Row tmpRow = parseRow(tmp);
				ret.addUnsignalizedRow(headerRow, tmpRow);
			}
		}
		
		/* Parse out control delay and level of service. */
		while ( (tmp = br.readLine()).trim().length() != 0 && !endOfFrame(tmp) ) {
			Pattern pat = Pattern.compile("^.*\t+(.*)$");
			Matcher m = pat.matcher(tmp);
			if ( m.matches() ) {
				if ( tmp.contains(Strings.CONTROL_DELAY) )
					ret.setControlDelay(m.group(1));
				else if ( tmp.contains(Strings.LOS) || tmp.contains(Strings.LEVEL_OF_SERVICE) ) 
					ret.setLOS(m.group(1));
			}
		}
		
		/* Skip to end of frame. */
		while ( !endOfFrame(br.readLine()) );
		
		return ret;
	}
	
	private static Row parseRow(String s) {
		Scanner sc = new Scanner(s);
		
		sc.useDelimiter("\t");
		
		Pattern any = Pattern.compile(".*"); //"^(.+?\t+).*");
		
		String key = sc.next(any).trim();
		
		sc.next(any);
		
		ArrayList<String> values = new ArrayList<String>(12);
		
		while ( sc.hasNext(any) ) {
			String toAdd = sc.next(any).trim();
			if ( toAdd.length() != 0 )
				values.add(toAdd);
			else values.add(null);
		}
		
		return new Row(key, values);
	}
	
	private static boolean endOfFrame(String s) {
		return s == null || s.contains("\u000c");
	}
	
	public static class Row {
		public final String KEY;
		public final ArrayList<String> VALUES;
		public Row(String key, ArrayList<String> values) {
			this.KEY = key;
			this.VALUES = values;
		}
	}
	
	public static void main(String[] args) throws IOException {
		for ( String s : new String[] {
				"/home/dccannon/Documents/lvam/LVAM-11/2020ANX_report.txt"
		} ) { // "Sample_AM.txt", "Sample_PM.txt", "Sample_Unsignalized.txt" } ) {
			System.out.println(s);

			for ( IntersectionSummary sum : parseAll(s) ) {
				System.out.println(sum.getCaption() + " #" + sum.getNumber() +
						" LOS: " + sum.getLOS() + " ControlDelay: " + sum.getControlDelay()
						+ " WBT: " + sum.get("Lane Configurations", Lane.WBT) + " "
						+ sum.get("Volume (vph)", Lane.WBT)
						+ " WBR: " + sum.get("Movement LOS", Lane.WBR) + " "
						+ sum.get("Volume (vph)", Lane.WBR));

			}

			System.out.println();
		}
	}
}
