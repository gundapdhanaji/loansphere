package com.loanservicing.verification;
import com.loanservicing.common.BusinessException;
import com.loanservicing.loan.BrokerTerms;
import com.loanservicing.loan.FundingShare;
import com.loanservicing.payment.internal.disbursement.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
public class OutstandingReportCheckTest {
    @org.junit.jupiter.api.Test void verify(){ main(new String[0]); }
    static BigDecimal b(String s){return new BigDecimal(s);}
    static void eq(BigDecimal actual,String expected){if(actual.compareTo(b(expected))!=0)throw new AssertionError(actual+" != "+expected);}
    public static void main(String[] args){
        var remaining=List.of(b("7200.00"),b("4800.00"));
        var p=PrincipalDistribution.allocate(b("946.19"),remaining);
        eq(p.get(0),"567.71"); eq(p.get(1),"378.48");
        var shares=List.of(new FundingShare(1L,b("7200"),b("0.6"),b("10"),b("12")),new FundingShare(2L,b("4800"),b("0.4"),b("10"),b("12")));
        var a=BrokerAllocationCalculator.allocate(b("120"),b("100"),b("53.31"),new BrokerTerms(1L,b("25"),b("40"),b("60")),shares);
        eq(a.skim(),"5"); eq(a.brokerLateFee(),"0"); eq(a.lenderLateFees().get(0),"0"); eq(a.lenderLateFees().get(1),"0");
        try {new BrokerTerms(1L,b("25"),b("40"),b("60")).requireServicerOnlyFees();throw new AssertionError("Expected policy rejection");}catch(BusinessException expected){}
        var start=LocalDate.of(2027,1,1);
        var schedule=ScheduleProjection.project(b("12000"),b("12"),b("1066.19"),b("0"),b("0"),start,start.plusMonths(11),5);
        if(schedule.size()!=12) throw new AssertionError("Expected 12 installments");
        eq(schedule.getFirst().principal(),"946.19"); eq(schedule.getFirst().closing(),"11053.81");
        eq(schedule.getLast().closing(),"0");
        for(var row:schedule){
            var parts=PrincipalDistribution.allocate(row.principal(),remaining);
            eq(parts.get(0).add(parts.get(1)),row.principal().toPlainString());
            remaining=List.of(remaining.get(0).subtract(parts.get(0)),remaining.get(1).subtract(parts.get(1)));
            eq(remaining.get(0).add(remaining.get(1)),row.closing().toPlainString());
        }
        eq(remaining.get(0),"0");eq(remaining.get(1),"0");
        // Small cents and legacy rounding correction at payoff.
        var cents=PrincipalDistribution.allocate(b("0.02"),List.of(b("0.01"),b("0.01"),b("0.01")));
        eq(cents.stream().reduce(BigDecimal.ZERO,BigDecimal::add),"0.02");
        System.out.println("PASS: fee ownership, first payment, 12 installments, lender principal reconciliation and payoff rounding");
    }
}
