package com.loanservicing.loan;
import java.math.BigDecimal;
import com.loanservicing.common.BusinessException;
/** Fixed contractual shares at boarding; no automatic broker entitlement. */
public record BrokerTerms(Long brokerId, BigDecimal skimPercent, BigDecimal lateFeePercent, BigDecimal lenderLateFeePercent) {
    public BrokerTerms {
        skimPercent = zeroIfNull(skimPercent); lateFeePercent = zeroIfNull(lateFeePercent);
        lenderLateFeePercent = zeroIfNull(lenderLateFeePercent);
        for (var p : new BigDecimal[]{skimPercent,lateFeePercent,lenderLateFeePercent})
            if(p.signum()<0 || p.compareTo(BigDecimal.valueOf(100))>0 || p.stripTrailingZeros().scale()>4)
                throw new BusinessException("Allocation percent must be 0..100 with at most four decimals");
        if(lateFeePercent.add(lenderLateFeePercent).compareTo(BigDecimal.valueOf(100))>0)
            throw new BusinessException("Late fee allocations exceed 100%");
        if(brokerId==null && (skimPercent.signum()>0 || lateFeePercent.signum()>0))
            throw new BusinessException("Broker required for broker allocation");
    }
    /** New boarding must follow the servicer-only late-fee policy. Old terms remain readable. */
    public BrokerTerms requireServicerOnlyFees() {
        if (lateFeePercent.signum() != 0 || lenderLateFeePercent.signum() != 0)
            throw new BusinessException("Late fees belong to the servicer; broker and lender late fee percentages must be zero");
        return this;
    }
    private static BigDecimal zeroIfNull(BigDecimal value) {return value==null?BigDecimal.ZERO:value;}
}
