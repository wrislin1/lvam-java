package brown.util;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.awt.print.*;

import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.print.attribute.standard.MediaPrintableArea;
import javax.print.attribute.standard.MediaSizeName;
import javax.print.attribute.standard.OrientationRequested;

import brown.core.Report;
import brown.gui.Dialogs.ErrorDialog;
import brown.gui.MainGUI;

public class ReportPrinter implements Printable {
	private final PrintRequestAttributeSet ATTR = new HashPrintRequestAttributeSet();
	private final MainGUI MAIN;
	
	public ReportPrinter(MainGUI main) {
		this.MAIN = main;
		
		ATTR.add(new MediaPrintableArea(0.25f, 0.25f, 11.0f, 14.0f, MediaPrintableArea.INCH));
		ATTR.add(MediaSizeName.NA_LETTER);
		ATTR.add(MediaSizeName.NA_LEGAL);
		ATTR.add(MediaSizeName.LEDGER);
		ATTR.add(OrientationRequested.LANDSCAPE);
	}
	
	@Override
	public int print(Graphics graphics, PageFormat pageFormat, int pageIndex)
			throws PrinterException {
		if ( pageIndex > 0 )
			return Printable.NO_SUCH_PAGE;
		
		Graphics2D g2 = (Graphics2D) graphics;

		Report r = MAIN.getReport();

		Rectangle2D printRegion = new Rectangle2D.Double(
				pageFormat.getImageableX(),
				pageFormat.getImageableY(),
				pageFormat.getImageableWidth(),
				pageFormat.getImageableHeight());

		double w = printRegion.getWidth();
		double h = r.getPreferredHeight(w);
		double startX = printRegion.getX();
		double startY = printRegion.getY();

		if (h > printRegion.getHeight()) {
			h = printRegion.getHeight();
			w = r.getPreferredWidth(h);
			startX += (printRegion.getWidth() - w) * 0.5;
		}

		startY += printRegion.getHeight() * 0.5 - h * 0.5;

		r.render(g2, (int) startX, (int) startY, (int) w);

		return Printable.PAGE_EXISTS;
	}
	
	public void doPageSetup() {
		PrinterJob job = PrinterJob.getPrinterJob();
		PageFormat pf = job.pageDialog(ATTR);
	}
	
	public void doPrint() {
		PrinterJob job = PrinterJob.getPrinterJob();
		
		if ( job.printDialog(ATTR) ) {
			try {
				PageFormat pf = job.getPageFormat(ATTR);

				Paper paper = pf.getPaper();
				double margin = 36;
				paper.setImageableArea(margin, margin, paper.getWidth() - margin * 2, paper.getHeight() - margin*2);
				pf.setPaper(paper);
				pf = job.validatePage(pf);

				Book book = new Book();
				book.append(this, pf);
				job.setPageable(book);
				job.print(ATTR);
			} catch (PrinterException e) {
				new ErrorDialog(e).show(null);
				e.printStackTrace();
			}
		}
	}
}
