package brown.util;

import brown.core.ApproachRenderer;
import brown.core.Block;
import brown.core.IntersectionSummary;
import brown.core.Report;
import org.apache.poi.ss.usermodel.*;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.Color;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Provides static utilities for generating Excel reports. These excel reports
 * are created using the template located in resources/report_template.xlsx.
 */
public class ExcelExporter {

    /**
     * Location of the report template. When built, the contents of resources
     * are moved into the JAR root. Thus, we access /resources/report_template.xlsx
     * with the URI /report_template.xlsx.
     */
    private static final String REPORT_TEMPLATE_PATH = "/report_template.xlsx";

    /**
     * Format to use for dates in the Excel report.
     */
    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("MM/dd/yy");

    /**
     * Rules for row expansions. These are variables (such as %COL1_GEOM) that,
     * when encountered in the report template, will cause values in the current
     * and subsequent cells to be populated with data.
     */
    private static final List<RowExpander> ROW_EXPANDERS = Collections.unmodifiableList(new LinkedList<RowExpander>() {{
        add(new RowExpander("\\%COL(\\d)_GEOM", Strings.LANE_CONFIGURATIONS, false));
        add(new RowExpander("\\%COL(\\d)_VOL_([AP])M", Strings.VOLUME, Strings.VOLUME_TWSC));
        add(new RowExpander("\\%COL(\\d)_VCR_([AP])M", Strings.LANE_GRP_VCRATIO, Strings.LANE_GRP_VCRATIO_TWSC));
        add(new RowExpander("\\%COL(\\d)_LOS_([AP])M", Strings.LANE_GRP_LOS, Strings.LANE_GRP_LOS_TWSC));
        add(new RowExpander("\\%COL(\\d)_DELAY_([AP])M", Strings.LANE_GRP_DELAY, Strings.LANE_GRP_DELAY_TWSC));
        add(new RowExpander("\\%COL(\\d)_95PQ_([AP])M", Strings.LANE_GRP_95PQ, Strings.LANE_GRP_95PQ_TWSC));
    }});

    /**
     * Write an Excel report for the given Report object to the given destination.
     *
     * @param report The Report to write
     * @param outFile The filename at which to create the report
     * @param conditionsName The name to give this report (e.g., the name of the conditions)
     * @throws IOException
     */
    public static void writeReport(Report report, File outFile, String conditionsName) throws IOException {
        // Create a new workbook from the template
        Workbook workbook = createFromTemplate();

        // Create a mapping from intersection to the columns in which that
        // intersection occurs (see class IntersectionData)
        LinkedHashSet<IntersectionData> intersections = new LinkedHashSet<>();
        for (Report.Column col: report.getColumns()) {
            for (IntersectionSummary xsect : col.getAMSummaries()) {
                intersections.add(new IntersectionData(report,
                                                       xsect.getCaption(),
                                                       xsect.getNumber()));
            }
        }

        // Update the summary sheet
        generateSummarySheet(workbook, intersections, conditionsName);

        // Create a sheet in the workbook for each intersection
        for (IntersectionData xsect : intersections) {
            createSheetForIntersection(workbook, xsect, conditionsName);
        }


        // Remove the template sheet
        workbook.removeSheetAt(0);

        // Write the final workbook
        FileOutputStream outStream = new FileOutputStream(outFile);
        workbook.write(outStream);
        outStream.close();
        workbook.close();
    }


    /**
     * Creates a temporary file that is a copy of the report_template and
     * returns a Workbook object for this temp copy.
     *
     * @return A Workbook for the temporary file.
     * @throws IOException
     */
    private static Workbook createFromTemplate() throws IOException {
        // Safely create a temporary file with a unique name
        File tmpFile = File.createTempFile("lvam-report", ".xlsx");

        // Delete this file (we just need a unique path; we're going to overwrite is)
        tmpFile.delete();

        // Copy the template out of the JAR to the unique path we created
        Files.copy(ExcelExporter.class.getResourceAsStream(REPORT_TEMPLATE_PATH),
                tmpFile.toPath());

        // Schedule the temporary file for deletion when the app closes.
        tmpFile.deleteOnExit();

        // Hand back a Workbook
        return WorkbookFactory.create(tmpFile);
    }

    /**
     * Create a sheet in the Workbook containing data on the provided
     * intersection.
     *
     * @param workbook The Workbook to modify.
     * @param intersection The IntersectionData for which to create the sheet.
     * @param conditionsName The name to give this report (e.g., the name of the conditions)
     */
    private static void createSheetForIntersection(Workbook workbook,
                                                   IntersectionData intersection,
                                                   String conditionsName) {

        // Clone the template sheet
        Sheet sheet = workbook.cloneSheet(0);

        // Name the sheet the intersection's caption with any illegal
        // characters removed.
        workbook.setSheetName(workbook.getNumberOfSheets() - 1,
                intersection.getCaption()
                        .replaceAll(":", " -")
                        .replaceAll("[^a-zA-Z0-9&\\. -]", ""));

        for (int i = sheet.getFirstRowNum(); i <= sheet.getLastRowNum(); i ++) {
            Row row = sheet.getRow(i);
            if (row == null || row.getFirstCellNum() < 0) continue;
            expandRow(row, intersection);  // Perform expansions, such as %COL1_VCR_AM
            for (short j = row.getFirstCellNum(); j <= row.getLastCellNum(); j ++) {
                Cell cell = row.getCell(j);
                makeReplacements(cell, intersection, conditionsName); // Perform variable replacements, such as %DATE
            }

        }
    }

    private static void addAllLaneDiagrams(Sheet sheet,
                                           IntersectionData intersection,
                                           int col, int row) {
        for (IntersectionSummary.Lane l : IntersectionSummary.Lane.values()) {
            sheet.getRow(row).getCell(col).setCellValue("");
            addLaneDiagram(sheet, intersection, l.HEADING, l.DIRECTION, col, row);
            col ++;
        }

    }

    private static void addLaneDiagram(Sheet sheet,
                                       IntersectionData intersection,
                                       IntersectionSummary.Heading heading,
                                       IntersectionSummary.Direction direction,
                                       int col, int row) {


        Workbook workbook = sheet.getWorkbook();
        byte[] img = getImageForApproach(intersection, heading, direction);
        int pictureIdx = workbook.addPicture(img, Workbook.PICTURE_TYPE_PNG);
        ClientAnchor anchor = workbook.getCreationHelper().createClientAnchor();
        anchor.setCol1(col);
        anchor.setRow1(row);
        anchor.setCol2(col + 1);
        anchor.setRow2(row + 1);
        Picture picture = sheet.createDrawingPatriarch().createPicture(anchor, pictureIdx);
    }

    /**
     * Make variable substitutions within the text of the cell itself.
     *
     * @param cell
     * @param intersection
     * @param conditionsName The name to give this report (e.g., the name of the conditions)
     */
    private static void makeReplacements(Cell cell, IntersectionData intersection, String conditionsName) {
        if (cell == null || cell.getCellType() != CellType.STRING) return;

        String val = cell.getStringCellValue();
        if (!val.contains("%")) return;

        val = val
            .replace("%CONDITIONS", conditionsName);

        if (intersection != null) {
            val = val
                    .replace("%INT_NUM", "" + intersection.getNumber())
                    .replace("%INT_NAME", "" + intersection.getCaption())
                    .replace("%DATE", DATE_FORMAT.format(new Date()))
                    .replace("%COL1_NAME", intersection.getColumnTitleIfExists(0))
                    .replace("%COL2_NAME", intersection.getColumnTitleIfExists(1))
                    .replace("%COL3_NAME", intersection.getColumnTitleIfExists(2))
                    .replace("%SIGNALIZED", intersection.getFirstAMSummary().isTWSC() ? "Unsignalized" : "Signalized");

            // Does it contain "%COL{n}_INTLOS_{A|P}M" ?
            Matcher m =  Pattern.compile("\\%COL(\\d)_INTLOS_([AP])M").matcher(val);
            if (m.find()) {
                int colNum = Integer.parseInt(m.group(1)) - 1;
                if (intersection.inColumn(colNum)) {
                    IntersectionSummary summary = m.group(2).equals("A")
                            ? intersection.getAMSummary(colNum)
                            : intersection.getPMSummary(colNum);
                    if (summary.isTWSC()) val = "TWSC";
                    else val = m.replaceAll(summary.getLOS() + " - " + summary.getControlDelay());
                } else {
                    val = "";
                }
            }
        }

        setCellValue(cell, val);
    }

    /**
     * Updates the summary sheet.
     *
     * @param workbook
     * @param instersections
     * @param conditionsName
     */
    private static void generateSummarySheet(Workbook workbook,
                                             Iterable<IntersectionData> intersections,
                                             String conditionsName) {
        Sheet summarySheet = workbook.getSheet("Summary");

        // Row iterator
        int i = 0;

        // Make replacements in contents of first 4 rows
        for (; i < 4; i++) {
            Row row = summarySheet.getRow(i);
            for (int cellNum = Math.max(row.getFirstCellNum(), 1); cellNum <= row.getLastCellNum(); cellNum ++) {
                Cell cell = row.getCell(cellNum);
                makeReplacements(cell, null, conditionsName);
            }

        }


        // Iterate through intersections and update corresponding template rows
        for (IntersectionData xsect : intersections) {
            // Each intersection occupies two rows.
            for (int x : new int[] { 0, 1 } ) {
                Row row = summarySheet.getRow(i);
                for (int cellNum = row.getFirstCellNum(); cellNum <= row.getLastCellNum(); cellNum ++) {
                    Cell cell = row.getCell(cellNum);
                    makeReplacements(cell, xsect, conditionsName);
                }

                i++;
            }
        }

        // Delete all remaining template rows after the last intersection
        for ( ; i <= summarySheet.getLastRowNum(); i ++ )
            summarySheet.removeRow(summarySheet.getRow(i));
    }

    /**
     * Search through the provided row for any variable that matches a
     * RowExpander rule. If a RowExpander variable is encountered, insert the
     * relevant data into the row.
     *
     * @param row The row to expand.
     * @param intersection The intersection to use for the expansion.
     */
    private static void expandRow(Row row, IntersectionData intersection) {
        // Queue of data to be inserted on current and subsequent cells
        LinkedList<String> queue = new LinkedList<>();

        for (int i = row.getFirstCellNum(); i <= row.getLastCellNum(); i ++) {
            Cell cell = row.getCell(i);
            if (!queue.isEmpty()) {
                // We previously encountered a valid row expander and populated
                // the queue with the data to insert. Now, we are inserting
                // that data into the row and removing it from the queue.
                setCellValue(cell, queue.removeFirst());
            } else if (cell != null && cell.getCellType() == CellType.STRING) {
                String val = cell.getStringCellValue();
                if (!val.contains("%")) continue;
                for (RowExpander r : ROW_EXPANDERS) {
                    if (r.signalizedKey.equals(Strings.LANE_CONFIGURATIONS) && r.matches(val)) {
                        addAllLaneDiagrams(row.getSheet(), intersection, i, row.getRowNum());
                    } else {
                        Collection<String> expansion = r.getExpansion(val, intersection);
                        if (!expansion.isEmpty()) {
                            queue.addAll(expansion);
                            i --; // Back it up so we overwrite the current cell too
                            break;
                        }
                    }

                }
            }

        }
    }

    private static byte[] getImageForApproach(IntersectionData intersection,
                                              IntersectionSummary.Heading heading,
                                              IntersectionSummary.Direction direction) {
        ApproachRenderer ap = new ApproachRenderer(
                intersection.getFirstAMSummary(),
                intersection.getFirstAMSummary(),
                heading,
                direction);

        BufferedImage img = new BufferedImage(500, 220, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = (Graphics2D) img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Fill transparent
        g2.setComposite(AlphaComposite.Clear);
        g2.fillRect(0, 0, img.getWidth(), img.getHeight());

        // Draw arrows in black
        g2.setComposite(AlphaComposite.Src);
        g2.setColor(Color.BLACK);

        AffineTransform at = g2.getTransform();
        double zoom = 18.0;
        at.translate(
                (img.getWidth() / 2.0) - (img.getWidth() * zoom) / 2.0,
                (img.getHeight() / 2.0) - (img.getHeight() * zoom) / 2.0
        );
        at.scale(zoom, zoom);
        g2.setTransform(at);

        ap.render(g2,
                img.getWidth() / 2,
                img.getHeight() / 2 - 14,
                false,
                IntersectionSummary.Heading.NORTH);

        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(img, "png", baos);
            return baos.toByteArray();
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException(e);
        }
    }

    /**
     * Sets the value of the given cell to the provided string. If the string
     * is numeric, it converts the string to a double and sets the cell type
     * to numeric. If the string is not numeric, it sets the cell type to
     * string.
     *
     * @param cell The cell to update.
     * @param val The string value to update the cell with.
     */
    private static void setCellValue(Cell cell, String val) {
        if (isNumeric(val)) {
            cell.setCellValue(Double.parseDouble(val));
            cell.setCellType(CellType.NUMERIC);
        } else {
            cell.setCellValue(val);
            cell.setCellType(CellType.STRING);
        }

    }

    private static boolean isNumeric(String s) {
        return s != null && s.matches("[-+]?\\d*\\.?\\d+");
    }

    /**
     * A representation of an intersection that is used by the ExcelExporter.
     * IntersectionData objects provide a convenient way to locate data about
     * a specific named intersection in a given Report.
     */
    private static class IntersectionData {
        private String intersectionName;
        private int intersectionNumber;
        private Report report;

        /**
         *
         * @param report The Report in which the intersection data can be found.
         * @param intersectionName The name of the intersection.
         * @param intersectionNumber The number of the intersection.
         */
        public IntersectionData(Report report, String intersectionName, int intersectionNumber) {
            this.report = report;
            this.intersectionName = intersectionName;
            this.intersectionNumber = intersectionNumber;
        }

        /**
         * Is this intersection defined in all columns of the report for both
         * AM and PM?
         *
         * @return True if it's in all columns, false otherwise.
         */
        public boolean inAllColumns() {
            return report.getColumns().stream().allMatch(col ->
                    findSummaryOptional(col.getAMSummaries()).isPresent() &&
                    findSummaryOptional(col.getPMSummaries()).isPresent()
            );
        }

        /**
         * Is this intersection defined in the given column?
         *
         * @param colNum
         * @return
         */
        public boolean inColumn(int colNum) {
            Report.Column col = report.getColumns().get(colNum);
            return findSummaryOptional(col.getAMSummaries()).isPresent() &&
                    findSummaryOptional(col.getPMSummaries()).isPresent();
        }

        /**
         * Get an unmodifiable list of columns.
         *
         * @return
         */
        public List<Report.Column> getColumns() {
            return Collections.unmodifiableList(report.getColumns());
        }

        /**
         * Get a specific column by index (0 returns the first column).
         *
         * @param n Index of the Column to return.
         * @return
         */
        public Report.Column getColumn(int n) {
            return report.getColumns().get(n);
        }

        /**
         * Convenience method to return the title of the given column if it
         * exists, or an empty string if it does not.
         *
         * @param n The number (beginning at 0) of the column.
         * @return
         */
        public String getColumnTitleIfExists(int n) {
            return this.inColumn(n)
                    ? this.getColumn(n).getTitle()
                    : "";
        }

        /**
         * Get the name / caption of this intersection.
         * @return
         */
        public String getCaption() {
            return intersectionName;
        }

        /**
         * Get the number of this intersection.
         * @return
         */
        public int getNumber() {
            return intersectionNumber;
        }

        /**
         * Get the AM summary for this intersection within the column
         * identified by index (colNum).
         *
         * @param colNum The index of the column to use.
         * @return
         */
        public IntersectionSummary getAMSummary(int colNum) {
            return getAMSummary(getColumn(colNum));
        }

        /**
         * Get the first AM Summary that is defined for this intersection.
         * @return
         */
        public IntersectionSummary getFirstAMSummary() {
            return report.getColumns().stream()
                    .map(col -> findSummaryOptional(col.getAMSummaries()))
                    .filter(x -> x.isPresent())
                    .findFirst()
                    .map(x -> x.orElse(null))
                    .orElse(null);
        }

        /**
         * Get the AM summary for this intersection within the provided
         * column .
         *
         * @param col The Column in which to retrieve the summary.
         * @return
         */
        public IntersectionSummary getAMSummary(Report.Column col) {
            return findSummary(col.getAMSummaries());
        }

        /**
         * Get the PM summary for this intersection within the column
         * identified by index (colNum).
         *
         * @param colNum The index of the column to use.
         * @return
         */
        public IntersectionSummary getPMSummary(int colNum) {
            return getPMSummary(getColumn(colNum));
        }

        /**
         * Get the AM summary for this intersection within the provided
         * column .
         *
         * @param col The Column in which to retrieve the summary.
         * @return
         */
        public IntersectionSummary getPMSummary(Report.Column col) {
            return findSummary(col.getPMSummaries());
        }

        /**
         * Search the provided list of summaries for one matching the name of
         * this intersection and return it as an Optional, or Optional.empty()
         * if no matching summary is found.
         *
         * @param summaries The list of summaries to search.
         * @return
         */
        private Optional<IntersectionSummary> findSummaryOptional(List<IntersectionSummary> summaries) {
            return summaries.stream()
                    .filter(x -> x.getCaption().equals(intersectionName))
                    .findFirst();
        }

        /**
         * Find a summary matching this intersection and throw an error if it
         * is not found.
         *
         * @param summaries
         * @return
         */
        private IntersectionSummary findSummary(List<IntersectionSummary> summaries) {
            return findSummaryOptional(summaries)
                .orElseThrow(() ->
                        new RuntimeException("Unable to find matching intersection summary.")
                );
        }

        @Override
        public int hashCode() {
            return intersectionName.hashCode() * 31 + intersectionNumber;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            IntersectionData that = (IntersectionData) o;
            return intersectionNumber == that.intersectionNumber &&
                    Objects.equals(intersectionName, that.intersectionName);
        }
    }

    /**
     * A RowExpander associates a regular expression with an IntersectionSummary
     * key. The regular expression may contain a group matching the column
     * number and group matching either AM or PM.
     *
     * When getExpansion is called with a string that matches the regular
     * expression, an expansion is created that contains the data for the
     * corresponding column, time of day, intersection, and IntersectionSummary
     * key.
     */
    private static class RowExpander {
        private Pattern pattern;
        private boolean hasAmPm;
        private String signalizedKey;
        private String twscKey;

        /**
         *
         * @param pattern The pattern to match.
         * @param signalizedKey The key to use for signalized intersections.
         * @param twscKey The key to use for two-way stop-controlled (TWSC) intersections.
         * @param hasAmPm Does the regular expression pattern include an AM/PM group?
         */
        public RowExpander(String pattern, String signalizedKey, String twscKey, boolean hasAmPm) {
            this.pattern = Pattern.compile(pattern);
            this.signalizedKey = signalizedKey;
            this.twscKey = twscKey;
            this.hasAmPm = hasAmPm;
        }

        public RowExpander(String pattern, String key) {
            this(pattern, key, key, true);
        }

        public RowExpander(String pattern, String key, boolean hasAmPm) {
            this(pattern, key, key, hasAmPm);
        }

        public RowExpander(String pattern, String signalizedKey, String twscKey) {
            this(pattern, signalizedKey, twscKey, true);
        }

        public boolean matches(String cellValue) {
            return pattern.matcher(cellValue).matches();
        }

        /**
         * Create an expansion for a cell with the given value. In the typical
         * case, the cellValue does not match this RowExpander's regular
         * expression, and an empty collection will be returned. If the
         * cellValue does match the regular expression, then a Collection
         * containing the data for the provided intersection is returned.
         *
         * @param cellValue The value of the cell to expand.
         * @param xsect The IntersectionData to use for expanding the cell, if it matches.
         * @return An empty list if the cellValue does not match the regular
         *         expression, or a list containing the data to insert into
         *         the spreadsheet for this intersection if the cellValue does
         *         match.
         */
        public Collection<String> getExpansion(String cellValue, IntersectionData xsect) {
            Matcher matcher = pattern.matcher(cellValue);
            if (!matcher.matches()) return Collections.emptyList();

            // Determine column number based upon the first matching group in
            // the regular expression (e.g., for %COL1_VOL_AM, this is 1)
            int colNum = Integer.parseInt(matcher.group(1)) - 1;

            if (!xsect.inColumn(colNum)) {
                return Collections.nCopies(IntersectionSummary.Lane.values().length, "");
            }

            // Get the correct intersection summary -- if regex has an AM/PM
            // group, use that to determine which summary to get. Otherwise,
            // use AM.
            IntersectionSummary summary = (!this.hasAmPm || matcher.group(2).equals("A"))
                ? xsect.getAMSummary(colNum)
                : xsect.getPMSummary(colNum);

            // List to return
            LinkedList<String> ret = new LinkedList<>();

            for (IntersectionSummary.Lane l : IntersectionSummary.Lane.values()) {
                String valueToAdd = summary.get(summary.isTWSC() ? this.twscKey : this.signalizedKey, l);

                // Weird rounding rules for control delay
                if (this.signalizedKey.equals(Strings.LANE_GRP_DELAY)) {
                    try {
                        Double d = Double.parseDouble(valueToAdd.replaceAll("[\\$\\s]", ""));
                        if (d > 999.0) valueToAdd = "999";
                        else if (d > 99.9) valueToAdd = Math.round(d) + "";
                    } catch (NullPointerException | NumberFormatException e) {}
                }

                ret.add(valueToAdd);
            }

            return ret;
        }

    }

}
