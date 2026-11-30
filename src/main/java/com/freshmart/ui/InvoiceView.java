package com.freshmart.ui;

import com.freshmart.billing.BillingService;
import com.freshmart.model.Bill;
import com.freshmart.model.Bill.CategoryCharge;
import com.freshmart.model.Invoice;
import com.freshmart.model.Order;
import com.freshmart.model.OrderItem;
import com.freshmart.util.Money;
import javafx.geometry.HPos;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.print.PageLayout;
import javafx.print.Printer;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.transform.Scale;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.math.BigDecimal;
/** The printable invoice document, plus the bill breakdown reused by the checkout preview. */
public class InvoiceView extends VBox {

    public InvoiceView(Invoice invoice, Order order) {
        getStyleClass().add("invoice");
        setMaxWidth(820);

        VBox brand = new VBox(2, Ui.label("FreshMart", "invoice-title"), Ui.label("Grocery Delivery System", "muted"));
        VBox meta = new VBox(3,
                Ui.label("INVOICE", "section-title"),
                Ui.label("Invoice No:  " + invoice.invoiceNumber()),
                Ui.label("Order ID:  " + invoice.orderId()),
                Ui.label("Invoice Date:  " + Ui.dateTime(invoice.issuedAt())));
        meta.setAlignment(Pos.TOP_RIGHT);
        HBox top = new HBox(brand, Ui.spacer(), meta);

        VBox billedTo = new VBox(3, Ui.label("BILLED TO", "invoice-head"),
                Ui.label(invoice.customerName(), "strong"),
                Ui.label("NIC: " + invoice.customerNic()),
                Ui.label("Contact: " + invoice.contactNumber()),
                Ui.label("Email: " + invoice.email()),
                wrapping("Address: " + invoice.deliveryAddress()));
        VBox delivery = new VBox(3, Ui.label("DELIVERY", "invoice-head"),
                Ui.label("Date: " + Ui.date(invoice.deliveryDate()), "strong"),
                Ui.label("Time slot: " + invoice.deliverySlot()),
                wrapping("Deliver to: " + invoice.deliveryAddress()));
        if (order != null) delivery.getChildren().add(Ui.row(6, Ui.label("Status:"), Ui.orderBadge(order.getStatus())));
        HBox.setHgrow(billedTo, Priority.ALWAYS);
        HBox.setHgrow(delivery, Priority.ALWAYS);
        billedTo.setPrefWidth(380);
        delivery.setPrefWidth(380);
        HBox parties = new HBox(24, billedTo, delivery);

        HBox totals = new HBox(Ui.spacer(), billSummary(invoice.bill(), null));

        getChildren().addAll(top, new Separator(), parties, new Separator(), itemsGrid(invoice), new Separator(), totals,
                Ui.label("Thank you for shopping with FreshMart. Prices are in Sri Lankan Rupees (LKR).", "muted", "small"));
    }

    private static Label wrapping(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE); // keep every wrapped line visible
        return label;
    }

    private static GridPane itemsGrid(Invoice invoice) {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("invoice-grid");
        String[] heads = {"PRODUCT ID", "PRODUCT NAME", "CATEGORY", "UNIT PRICE", "QTY", "SUBTOTAL"};
        double[] widths = {90, 200, 150, 110, 45, 115};
        for (int c = 0; c < heads.length; c++) {
            ColumnConstraints cc = new ColumnConstraints(widths[c]);
            if (c >= 3) cc.setHalignment(HPos.RIGHT);
            grid.getColumnConstraints().add(cc);
            grid.add(Ui.label(heads[c], "invoice-head"), c, 0);
        }
        int row = 1;
        for (OrderItem item : invoice.items()) {
            grid.addRow(row++, new Label(item.productId()), wrapping(item.productName()), new Label(item.category().toString()),
                    new Label(Money.format(item.unitPrice())), new Label(String.valueOf(item.quantity())),
                    new Label(Money.format(item.subtotal())));
        }
        return grid;
    }

    /**
     * Every calculation step of the bill, one line each, so the customer can check the arithmetic.
     * Used on the invoice and as the live preview on the checkout screen.
     */
    public static GridPane billSummary(Bill bill, BigDecimal minimumOrder) {
        GridPane grid = new GridPane();
        grid.getStyleClass().add("invoice-grid");
        // The description column grows/shrinks with its container; the amount column stays readable.
        ColumnConstraints description = new ColumnConstraints(180, 280, Double.MAX_VALUE);
        description.setHgrow(Priority.ALWAYS);
        ColumnConstraints amount = new ColumnConstraints(150, 155, 170);
        amount.setHalignment(HPos.RIGHT);
        grid.getColumnConstraints().addAll(description, amount);
        int row = 0;

        grid.addRow(row++, Ui.label("Product total", "strong"), Ui.label(Money.format(bill.productTotal()), "strong"));
        if (bill.discountApplied()) {
            for (CategoryCharge c : bill.categoryCharges()) {
                grid.addRow(row++, wrapping("Discount - " + c.category() + " (" + Money.percent(c.discountRate())
                        + " of " + Money.format(c.subtotal()) + ")"), Ui.label("- " + Money.format(c.discount()), "success-text"));
            }
        } else {
            Label none = Ui.label("Discount: not applicable (product total is not above "
                    + Money.format(BillingService.DISCOUNT_THRESHOLD) + ")", "muted", "small");
            none.setWrapText(true);
            grid.add(none, 0, row++, 2, 1);
        }
        grid.addRow(row++, new Label("Delivery fee"), new Label(Money.format(bill.deliveryFee())));
        for (CategoryCharge c : bill.categoryCharges()) {
            grid.addRow(row++, wrapping("Tax - " + c.category() + " (" + Money.percent(c.taxRate())
                    + " of " + Money.format(c.taxableAmount()) + ")"), new Label(Money.format(c.tax())));
        }
        Separator line = new Separator();
        grid.add(line, 0, row++, 2, 1);
        grid.addRow(row, Ui.label("Final payable amount", "invoice-total"), Ui.label(Money.format(bill.finalAmount()), "invoice-total"));
        if (minimumOrder != null) {
            Label min = Ui.label("Minimum order value for these products: " + Money.format(minimumOrder),
                    "muted", "small");
            grid.add(min, 0, ++row, 2, 1);
        }
        return grid;
    }

    /** Sends the invoice to a printer (choose "Microsoft Print to PDF" to save it as a PDF). */
    public static void print(Node node, Window owner) {
        PrinterJob job = PrinterJob.createPrinterJob();
        if (job == null) {
            Ui.error("Printing unavailable", "No printer is installed on this computer.");
            return;
        }
        Printer before = job.getPrinter();
        if (!job.showPrintDialog(owner)) return;
        // Choosing another printer in the dialog can keep the first printer's page size (a label printer's
        // narrow page shrank the invoice to a dot), so take the page from the chosen printer.
        PageLayout page = job.getPrinter().equals(before)
                ? job.getJobSettings().getPageLayout() : job.getPrinter().getDefaultPageLayout();
        double scale = Math.min(1, Math.min(page.getPrintableWidth() / node.getBoundsInParent().getWidth(),
                page.getPrintableHeight() / node.getBoundsInParent().getHeight()));
        Scale fit = new Scale(scale, scale);
        node.getTransforms().add(fit);
        boolean printed = job.printPage(page, node);
        node.getTransforms().remove(fit);
        if (printed) job.endJob();
        else Ui.error("Printing failed", "The invoice could not be sent to the printer.");
    }

    /** Opens the invoice (with the order's current status) in its own window. */
    public static void showWindow(Window owner, Invoice invoice, Order order) {
        InvoiceView view = new InvoiceView(invoice, order);
        ScrollPane scroll = new ScrollPane(view);
        scroll.setFitToWidth(true);

        Button print = new Button("Print / Save as PDF");
        print.getStyleClass().add("primary");
        Button close = new Button("Close");
        close.getStyleClass().add("secondary");
        HBox actions = Ui.row(10, Ui.spacer(), close, print);
        actions.setPadding(new Insets(12, 20, 12, 20));

        BorderPane root = new BorderPane(scroll);
        root.setBottom(actions);
        Stage window = new Stage();
        window.initOwner(owner);
        window.initModality(Modality.WINDOW_MODAL);
        window.setTitle("Invoice " + invoice.invoiceNumber() + " - Order " + invoice.orderId());
        Scene scene = new Scene(root, 880, 760);
        scene.getStylesheets().add(Ui.STYLESHEET);
        window.setScene(scene);
        print.setOnAction(e -> print(view, window));
        close.setOnAction(e -> window.close());
        window.show();
    }
}
