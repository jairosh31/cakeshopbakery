package mysystem;

import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.print.Doc;
import javax.print.DocFlavor;
import javax.print.DocPrintJob;
import javax.print.PrintException;
import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.SimpleDoc;
import javax.print.attribute.HashPrintRequestAttributeSet;
import javax.print.attribute.PrintRequestAttributeSet;
import javax.swing.JOptionPane;

/**
 * Generates and automatically prints a receipt after an order is placed.
 */
public class ReceiptPrinter implements Printable {

    private static final int RECEIPT_WIDTH_CHARS = 42;
    private static final String SHOP_NAME = "CAKE SHOP";
    private static final String LINE = "------------------------------------------";

    private final int orderId;
    private final String customerName;
    private final String customerEmail;
    private final String product;
    private final int quantity;
    private final double unitPrice;
    private final double total;
    private final String location;
    private final String dateTime;

    private String[] lines;
    private Font font;
    private int lineHeight;

    public ReceiptPrinter(int orderId, String customerName, String customerEmail,
                          String product, int quantity, double unitPrice,
                          double total, String location) {
        this(orderId, customerName, customerEmail, product, quantity, unitPrice, total, location, null);
    }

    /** Constructor with optional order date (e.g. created_at from DB) for admin view. */
    public ReceiptPrinter(int orderId, String customerName, String customerEmail,
                          String product, int quantity, double unitPrice,
                          double total, String location, String orderDateTime) {
        this.orderId = orderId;
        this.customerName = customerName != null ? customerName : "";
        this.customerEmail = customerEmail != null ? customerEmail : "";
        this.product = product != null ? product : "";
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.total = total;
        this.location = location != null ? location : "";
        this.dateTime = (orderDateTime != null && !orderDateTime.trim().isEmpty())
                ? orderDateTime.trim()
                : new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        buildReceiptLines();
    }

    private void buildReceiptLines() {
        String[] parts = {
            "",
            center(SHOP_NAME),
            center("RECEIPT"),
            LINE,
            "Order #: " + orderId,
            "Date: " + dateTime,
            LINE,
            "Customer: " + truncate(customerName, RECEIPT_WIDTH_CHARS - 10),
            "Email: " + truncate(customerEmail, RECEIPT_WIDTH_CHARS - 7),
            LINE,
            "Item: " + truncate(product, RECEIPT_WIDTH_CHARS - 6),
            "Qty: " + quantity + " x " + String.format("%.2f", unitPrice),
            LINE,
            "Total: " + String.format("%.2f", total),
            LINE,
            "Delivery: " + truncate(location, RECEIPT_WIDTH_CHARS - 10),
            LINE,
            center("Thank you!"),
            center("Please come again."),
            ""
        };
        lines = parts;
    }

    /** Returns the receipt as plain text (for on-screen view). */
    public String getReceiptText() {
        return String.join("\n", lines);
    }

    private static String center(String s) {
        if (s == null) s = "";
        int pad = (RECEIPT_WIDTH_CHARS - s.length()) / 2;
        if (pad <= 0) return s;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < pad; i++) sb.append(' ');
        sb.append(s);
        return sb.toString();
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) return "";
        s = s.trim();
        if (s.length() <= maxLen) return s;
        return s.substring(0, maxLen - 3) + "...";
    }

    /**
     * Sends the receipt to the default printer without showing a dialog.
     * If no printer is available or print fails, shows an error message.
     */
    public void print() {
        PrintService defaultService = PrintServiceLookup.lookupDefaultPrintService();
        if (defaultService == null) {
            fallbackPrintWithDialog();
            return;
        }
        try {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setPrintable(this);
            job.setPrintService(defaultService);
            DocFlavor flavor = DocFlavor.SERVICE_FORMATTED.PRINTABLE;
            Doc doc = new SimpleDoc(this, flavor, null);
            DocPrintJob docJob = defaultService.createPrintJob();
            PrintRequestAttributeSet attrs = new HashPrintRequestAttributeSet();
            try {
                docJob.print(doc, attrs);
            } catch (PrintException ex) {
                Logger.getLogger(ReceiptPrinter.class.getName()).log(Level.SEVERE, null, ex);
            }
        } catch (PrinterException e) {
            fallbackPrintWithDialog();
        }
    }

    private void fallbackPrintWithDialog() {
        try {
            PrinterJob job = PrinterJob.getPrinterJob();
            job.setPrintable(this);
            if (job.printDialog()) {
                job.print();
            }
        } catch (PrinterException ex) {
            JOptionPane.showMessageDialog(null,
                "Could not print receipt: " + ex.getMessage(),
                "Print Error",
                JOptionPane.WARNING_MESSAGE);
        }
    }

    @Override
    public int print(Graphics g, PageFormat pf, int pageIndex) throws PrinterException {
        if (pageIndex > 0) {
            return NO_SUCH_PAGE;
        }
        Graphics2D g2 = (Graphics2D) g;
        g2.translate(pf.getImageableX(), pf.getImageableY());
        int fontSize = 10;
        font = new Font(Font.MONOSPACED, Font.PLAIN, fontSize);
        g2.setFont(font);
        lineHeight = g2.getFontMetrics(font).getHeight() + 2;
        int y = lineHeight;
        for (String line : lines) {
            g2.drawString(line, 0, y);
            y += lineHeight;
        }
        return PAGE_EXISTS;
    }
}
