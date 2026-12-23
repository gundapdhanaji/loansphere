package com.loanservicing.notification.internal;

import com.loanservicing.borrower.BorrowerApi;
import com.loanservicing.borrower.BorrowerDto;
import com.loanservicing.loan.LoanDefaultedEvent;
import com.loanservicing.payment.PaymentPostedEvent;
import com.loanservicing.payment.PaymentReturnedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;


/** Enqueue durable email work in the publishing business transaction. SMTP runs only later in the worker. */
@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final BorrowerApi borrowerApi;
    private final EmailQueue sender;

    @EventListener
    public void onPaymentPosted(PaymentPostedEvent e) {
        BorrowerDto b = borrowerApi.get(e.borrowerId());
        if (!b.sendPaymentReceipts()) {
            return;
        }
        String body = e.loanPaidOff()
                ? "Congratulations! Your payment of " + e.amount() + " paid off your loan."
                : "We received your payment of " + e.amount() + ". Your next payment is due on " + e.nextDueDate() + ".";
        sender.enqueue("PAYMENT_POSTED:"+e.paymentId(),e.loanId(),e.paymentId(),b.email(), "Payment received (#" + e.paymentId() + ")", "Hello " + b.fullName() + ",\n" + body);
    }

    @EventListener
    public void onPaymentReturned(PaymentReturnedEvent e) {
        BorrowerDto b = borrowerApi.get(e.borrowerId());
        sender.enqueue("PAYMENT_RETURNED:"+e.paymentId(),e.loanId(),e.paymentId(),b.email(), "Your payment was returned",
                "Hello " + b.fullName() + ",\nYour payment of " + e.amount() + " was returned by your bank ("
                        + e.reason() + "). An NSF fee of " + e.nsfFee() + " has been added to your loan. "
                        + "Please make the payment again.");
    }

    @EventListener
    public void onLoanDefaulted(LoanDefaultedEvent e) {
        BorrowerDto b = borrowerApi.get(e.borrowerId());
        if (!b.sendLateNotices()) {
            return;
        }
        sender.enqueue(null,e.loanId(),null,b.email(), "Loan " + e.loanNumber() + " is past due",
                "Hello " + b.fullName() + ",\nYour loan is " + e.daysPastDue()
                        + " days past due. Please contact us to bring it current.");
    }
}
