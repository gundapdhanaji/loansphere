package com.loanservicing.verification;

import com.loanservicing.common.Money;
import com.loanservicing.loan.*;
import com.loanservicing.payment.internal.disbursement.*;
import java.math.BigDecimal;
import java.util.List;
public class AllocationCheckTest {
    @org.junit.jupiter.api.Test
    void verify() { main(new String[0]); }

  static BigDecimal b(String x){return new BigDecimal(x);}
  static void eq(String name, BigDecimal actual,String expected){if(actual.compareTo(b(expected))!=0)throw new AssertionError(name+": "+actual+" != "+expected);System.out.println("PASS "+name);}
  public static void main(String[] args){
    var shares=List.of(new FundingShare(1L,b("60000"),b("0.6"),b("10"),b("12")),new FundingShare(2L,b("40000"),b("0.4"),b("10"),b("12")));
    var s=DistributionCalculator.split(b("1000"),b("1000"),shares);
    eq("principal A",s.get(0).principal(),"600");eq("principal B",s.get(1).principal(),"400");eq("interest A",s.get(0).interest(),"500");eq("interest B",s.get(1).interest(),"333.33");
    var a=BrokerAllocationCalculator.allocate(b("1000"),b("833.33"),b("100"),new BrokerTerms(1L,b("100"),b("40"),b("60")),shares);
    eq("broker skim",a.skim(),"166.67");eq("broker late fee",a.brokerLateFee(),"0");eq("lender A late fee",a.lenderLateFees().get(0),"0");eq("lender B late fee",a.lenderLateFees().get(1),"0");
    eq("conservation",s.get(0).total().add(s.get(1).total()).add(a.skim()).add(a.brokerLateFee()).add(a.lenderLateFees().get(0)).add(a.lenderLateFees().get(1)),"2000");
    var none=BrokerAllocationCalculator.allocate(b("1000"),b("833.33"),b("100"),new BrokerTerms(null,null,null,null),shares);eq("no contract means no broker skim",none.skim(),"0");eq("no contract means no lender late share",none.lenderLateFees().get(0),"0");
    var cent=BrokerAllocationCalculator.allocate(b("0"),b("0"),b("0.01"),new BrokerTerms(1L,b("0"),b("50"),b("50")),shares);eq("one cent retained by servicer",cent.brokerLateFee().add(cent.lenderLateFees().get(0)).add(cent.lenderLateFees().get(1)),"0");
    try{new BrokerTerms(1L,b("100"),b("41"),b("60"));throw new AssertionError("accepted shares > 100");}catch(com.loanservicing.common.BusinessException ok){System.out.println("PASS invalid share rejected");}
  }
}
