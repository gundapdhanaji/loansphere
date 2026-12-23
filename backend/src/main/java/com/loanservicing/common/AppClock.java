package com.loanservicing.common;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/*
 The application's clock. Services call LocalDate.now(clock) instead of LocalDate.now().
 Why? Late fees and defaults depend on dates. In local development you can
"time travel" (POST /api/v1/dev/clock/advance?days=40) to test them without waiting.
In local mode the base clock is fixed at startup; in production the offset is always zero.
 */
public class AppClock extends Clock {

    private final Clock base;
    private volatile long offsetDays;

    public AppClock(Clock base) {
        this.base = base;
    }

    public void advanceDays(long days) {
        offsetDays = Math.addExact(offsetDays, days);
    }

    public void reset() {
        offsetDays = 0;
    }

    public long offsetDays() {
        return offsetDays;
    }

    @Override
    public ZoneId getZone() {
        return base.getZone();
    }

    @Override
    public Clock withZone(ZoneId zone) {
        AppClock copy = new AppClock(base.withZone(zone));
        copy.offsetDays = this.offsetDays;
        return copy;
    }

    @Override
    public Instant instant() {
        return base.instant().atZone(getZone()).plusDays(offsetDays).toInstant();
    }
}
