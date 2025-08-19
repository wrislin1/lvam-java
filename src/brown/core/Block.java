package brown.core;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.IOException;

public abstract class Block {
	public BufferedImage getImage(int width) { 
		BufferedImage ret = new BufferedImage(width, (int) getPreferredHeight(width), BufferedImage.TYPE_3BYTE_BGR);
		Graphics2D g2 = ret.createGraphics();
		
		/* Clear image. */
		g2.setColor(Color.WHITE);
		g2.fillRect(0, 0, ret.getWidth(), ret.getHeight());
		
		render(g2, 0, 0, width);
		
		g2.dispose();
		
		return ret;
	}

	public void copy(int width) {
		BufferedImage img = getImage(width);
		
		Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
		TransferableImage trans = new TransferableImage(img);
		clipboard.setContents(trans, null);
	}
	
	public static final AffineTransform applyTransform(Graphics2D g2, int newOriginX, int newOriginY, double widthScaling, double heightScaling) {
		AffineTransform ret = g2.getTransform();
		
		/* Apply shift transform to relocate (x, y) to (0, 0). */
		g2.translate(newOriginX, newOriginY);
		/* Apply scaling transform: 100x100 -> WxW */
		g2.scale(widthScaling, heightScaling);
		
		return ret;
	}
	
	public abstract double getPreferredHeight(double width);
	
	public abstract void render(Graphics2D g, int x, int y, int width);
	
	private class TransferableImage implements Transferable {
		private final Image IMG;
		
		public TransferableImage(Image img) {
			this.IMG = img;
		}
		
		@Override
		public DataFlavor[] getTransferDataFlavors() {
			return new DataFlavor[] { DataFlavor.imageFlavor };
		}

		@Override
		public boolean isDataFlavorSupported(DataFlavor flavor) {
			return flavor.equals(DataFlavor.imageFlavor);
		}

		@Override
		public Object getTransferData(DataFlavor flavor)
				throws UnsupportedFlavorException, IOException {
			if ( !isDataFlavorSupported(flavor) )
				throw new UnsupportedFlavorException(flavor);
			return IMG;
		}
		
	}
}
