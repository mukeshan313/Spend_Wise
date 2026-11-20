import com.lowagie.text.*;
import com.lowagie.text.pdf.*;

import java.awt.Color;
import java.io.FileOutputStream;

/**
 * Generates a sample bank statement PDF that the CashCompass PDF parser
 * will correctly recognise.
 *
 * Compile & run from C:\Project_CashCompass\tools using:
 *   javac -cp ".;..\backend\target\dependency\*" GenerateSamplePDF.java
 *   java  -cp ".;..\backend\target\dependency\*" GenerateSamplePDF
 *
 * But we use Maven exec:java instead (see the pom.xml exec below).
 *
 * Key rule the parser requires:
 *   Each transaction MUST be on ONE line and MUST contain BOTH a date
 *   (dd/MM/yyyy format) AND a numeric amount.  The description comes
 *   after those tokens on the same line.
 *
 * Line format used here (matches parser's DATE_PATTERNS + AMOUNT_PATTERN):
 *   DD/MM/YYYY   <description>   Rs. AMOUNT
 */
public class GenerateSamplePDF {

    static final String OUT = "C:\\Project_CashCompass\\sample_bank_statement.pdf";

    // Transactions: { date, description, amount }
    static final String[][] TXN = {
        {"01/11/2026", "Swiggy order food delivery",        "500.00"},
        {"02/11/2026", "Amazon shopping electronics",       "1200.00"},
        {"03/11/2026", "BSES electricity bill payment",     "2400.00"},
        {"04/11/2026", "Uber ride to airport",              "350.00"},
        {"05/11/2026", "Zomato dinner delivery",            "480.00"},
        {"06/11/2026", "Flipkart shopping order",           "999.00"},
        {"07/11/2026", "Jio mobile recharge",               "239.00"},
        {"08/11/2026", "Dominos pizza order",               "620.00"},
        {"09/11/2026", "IRCTC train ticket booking",        "1850.00"},
        {"10/11/2026", "BigBasket grocery order",           "1100.00"},
        {"11/11/2026", "Myntra clothing purchase",          "1499.00"},
        {"12/11/2026", "Airtel broadband bill",             "799.00"},
        {"13/11/2026", "Ola cab ride home",                 "280.00"},
        {"14/11/2026", "KFC fast food order",               "430.00"},
        {"15/11/2026", "HPCL petrol station",               "2000.00"},
        {"16/11/2026", "Netflix subscription payment",      "649.00"},
        {"17/11/2026", "Nykaa cosmetics order",             "760.00"},
        {"18/11/2026", "Dmart grocery shopping",            "1340.00"},
        {"19/11/2026", "Makemytrip flight booking",         "5600.00"},
        {"20/11/2026", "Meesho fashion order",              "399.00"},
    };

    public static void main(String[] args) throws Exception {
        Document doc = new Document(PageSize.A4, 40, 40, 60, 40);
        PdfWriter.getInstance(doc, new FileOutputStream(OUT));
        doc.open();

        Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, new Color(37, 99, 235));
        Font sub   = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(100, 116, 139));
        Font head  = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);
        Font body  = FontFactory.getFont(FontFactory.HELVETICA, 10, new Color(31, 41, 55));
        Font mono  = FontFactory.getFont(FontFactory.COURIER, 10, new Color(31, 41, 55));

        // ----- Header -----
        doc.add(new Paragraph("CashCompass Bank", title));
        doc.add(new Paragraph("Account Statement — November 2026", sub));
        doc.add(new Paragraph("Account No: XXXX-XXXX-1234   |   Name: Mukesh   |   IFSC: SPWB0001234", sub));
        doc.add(Chunk.NEWLINE);

        // ----- Table -----
        PdfPTable table = new PdfPTable(new float[]{2f, 5f, 2f});
        table.setWidthPercentage(100);

        // Header row
        for (String h : new String[]{"Date", "Description", "Amount (Rs.)"}) {
            PdfPCell c = new PdfPCell(new Phrase(h, head));
            c.setBackgroundColor(new Color(37, 99, 235));
            c.setPadding(7);
            c.setBorderColor(new Color(37, 99, 235));
            table.addCell(c);
        }

        // Transaction rows
        boolean alt = false;
        double total = 0;
        for (String[] t : TXN) {
            Color bg = alt ? new Color(248, 250, 252) : Color.WHITE;
            alt = !alt;
            total += Double.parseDouble(t[2]);

            PdfPCell dateCell = new PdfPCell(new Phrase(t[0], mono));
            PdfPCell descCell = new PdfPCell(new Phrase(t[1], body));
            PdfPCell amtCell  = new PdfPCell(new Phrase("Rs. " + t[2], body));

            for (PdfPCell cell : new PdfPCell[]{dateCell, descCell, amtCell}) {
                cell.setPadding(6);
                cell.setBackgroundColor(bg);
                cell.setBorderColor(new Color(229, 231, 235));
            }
            amtCell.setHorizontalAlignment(Element.ALIGN_RIGHT);

            table.addCell(dateCell);
            table.addCell(descCell);
            table.addCell(amtCell);
        }

        // Total row
        PdfPCell emptyCell = new PdfPCell(new Phrase(""));
        PdfPCell totLabelCell = new PdfPCell(new Phrase(
            "Total Debit", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(31, 41, 55))));
        PdfPCell totAmtCell = new PdfPCell(new Phrase(
            String.format("Rs. %.2f", total),
            FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(220, 38, 38))));

        for (PdfPCell c : new PdfPCell[]{emptyCell, totLabelCell, totAmtCell}) {
            c.setPadding(7);
            c.setBorderColor(new Color(229, 231, 235));
            c.setBackgroundColor(new Color(254, 242, 242));
        }
        totAmtCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        table.addCell(emptyCell);
        table.addCell(totLabelCell);
        table.addCell(totAmtCell);

        doc.add(table);

        // ----- Footer -----
        doc.add(Chunk.NEWLINE);
        Font foot = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8, new Color(150, 150, 150));
        Paragraph footer = new Paragraph("Generated by CashCompass Bank  |  This is a sample statement for testing.", foot);
        footer.setAlignment(Element.ALIGN_CENTER);
        doc.add(footer);

        doc.close();
        System.out.println("PDF created: " + OUT);
        System.out.println("Transactions: " + TXN.length);
        System.out.printf("Total debit: Rs. %.2f%n", total);
    }
}
