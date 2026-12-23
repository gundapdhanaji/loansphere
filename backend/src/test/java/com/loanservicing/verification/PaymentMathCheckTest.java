package com.loanservicing.verification;

import com.loanservicing.loan.internal.*;
import com.loanservicing.common.BusinessException;
import java.math.BigDecimal;
import java.util.List;

public class PaymentMathCheckTest {
    @org.junit.jupiter.api.Test
    void verify() { main(new String[0]); }

    static BigDecimal n(String s) { return new BigDecimal(s); }
    static void eq(String expected, BigDecimal actual) {
        if (n(expected).compareTo(actual)!=0) throw new AssertionError(expected+" != "+actual);
    }
    public static void main(String[] args) {
        eq("50", LateFeeCalculator.calculate(n("1000"),n("5"),n("25")));
        eq("75", LateFeeCalculator.calculate(n("1000"),n("5"),n("75")));
        eq("0", LateFeeCalculator.calculate(n("1000"),n("0"),n("0")));
        var charges = List.of(new PaymentAllocator.OpenCharge(1L,n("50")));
        var due = PaymentAllocator.installment(n("10000"),n("12"),n("1000"),n("50"),n("50"),charges);
        eq("1150",due.total());
        eq("10250",PaymentAllocator.payoff(due,n("10000")));
        var a = PaymentAllocator.allocate(n("10250"),n("10000"),n("12"),n("1000"),n("50"),n("50"),charges);
        eq("10000",a.principal().add(a.extraPrincipal()));
        try { PaymentAllocator.allocate(n("1149.99"),n("10000"),n("12"),n("1000"),n("50"),n("50"),charges); throw new AssertionError("accepted too little"); } catch (BusinessException expected) {}
        try { PaymentAllocator.allocate(n("10250.01"),n("10000"),n("12"),n("1000"),n("50"),n("50"),charges); throw new AssertionError("accepted overpayment"); } catch (BusinessException expected) {}
        System.out.println("8 payment math checks passed");
    }
}
