package com.loanservicing.payment.internal.scheduler;

import com.loanservicing.common.BankDetails;
import com.loanservicing.payment.internal.disbursement.DistributionService;
import com.loanservicing.payment.internal.gateway.FakeAchGateway;
import com.loanservicing.payment.internal.reversal.NsfService;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PaymentJobsServiceTest {
    @Test
    void failedReturnRemainsQueuedAndSuccessfulRetryAcknowledgesIt() {
        var gateway = new FakeAchGateway();
        var nsf = mock(NsfService.class);
        var distributions = mock(DistributionService.class);
        var jobs = new PaymentJobsService(gateway, nsf, distributions);
        var result = gateway.debit(new BankDetails("Test Borrower", "111000025", "12340000"), new BigDecimal("100"), "test");
        assertTrue(result.accepted());
        var r = gateway.fetchReturns().getFirst();
        when(nsf.processReturn(r.traceNumber(), r.returnCode(), r.reason()))
            .thenThrow(new IllegalStateException("test failure")).thenReturn(true);
        assertThrows(IllegalStateException.class, jobs::nightlyDisbursements);
        assertEquals(1, gateway.fetchReturns().size());
        verifyNoInteractions(distributions);
        assertEquals(1, jobs.processAchReturns());
        assertTrue(gateway.fetchReturns().isEmpty());
        assertEquals(0, jobs.processAchReturns());
        verify(nsf, times(2)).processReturn(r.traceNumber(), r.returnCode(), r.reason());
    }
}
