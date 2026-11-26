package com.ims.stockmanagement.loans;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class LoanOverdueScheduler {
    private final LoanService loans;

    public LoanOverdueScheduler(LoanService loans) {
        this.loans = loans;
    }

    @Scheduled(cron = "0 0 * * * *")
    public void markOverdue() {
        loans.markOverdue();
    }
}
