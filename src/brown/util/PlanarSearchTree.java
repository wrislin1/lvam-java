package brown.util;

import java.awt.Point;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.Map.Entry;
import java.util.TreeMap;

public class PlanarSearchTree<V> {
	private class Region {
		private final Shape S;
		private final V VALUE;
		
		public Region(Shape s, V val) {
			this.S = s;
			this.VALUE = val;
		}
		
		public boolean contains(int x, int y) {
			System.out.println ( "Does " + S.getBounds2D() + " contain (" + x + ", " + y + ")?");
			return S.getBounds2D().contains(x, y);
		}
	}
	
	private TreeMap<Integer, TreeMap<Integer, Region>> searchTree = new TreeMap<Integer, TreeMap<Integer, Region>>();
	
	public void put(Shape s, V value) {
		Rectangle2D bounds = s.getBounds2D();
		
		int centerX = (int) bounds.getCenterX();
		int centerY = (int) bounds.getCenterY();
		
		Region rect = new Region(s, value);
		
		TreeMap<Integer, Region> column = searchTree.get(centerX);
		if ( column == null ) {
			column = new TreeMap<Integer, Region>();
			searchTree.put(centerX, column);
		}
		column.put(centerY, rect);
	}
	
	public void clear() {
		searchTree.clear();
	}

	private <T> T nearest(TreeMap<Integer, T> map, Integer x) {
		Entry<Integer, T> e1 = map.ceilingEntry(x);
		Entry<Integer, T> e2 = map.floorEntry(x);
		
		if ( e1 == null )
			return e2 == null ? null : e2.getValue();
		if ( e2 == null )
			return e1 == null ? null : e1.getValue();
		
		int off1 = Math.abs(x - e1.getKey());
		int off2 = Math.abs(x - e2.getKey());
		
		if ( off1 < off2 )
			return e1.getValue();
		else
			return e2.getValue();
		
	}
	
	public V find(int x, int y) {
		System.out.println(searchTree);
		TreeMap<Integer, Region> column = nearest(searchTree, x);
		if ( column == null )
			return null;
		Region ret = nearest(column, y);
		if ( ret == null )
			return null;
		if ( ret.contains(x, y) )
			return ret.VALUE;
		return null;
	}	
	
	public V find(Point p) {
		return find(p.x, p.y);
	}
}
