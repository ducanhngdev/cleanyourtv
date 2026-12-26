package com.gathin.tvhome;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GreetingRuleTest {
    @Test
    public void wakeGreetsOnceAndUsesUpTheIdleOne() {
        GreetingRule r = new GreetingRule(GreetingRule.ALWAYS);
        assertFalse(r.wakeDue(1000));
        r.wake(1000);
        assertTrue(r.wakeDue(2000));
        r.shown();
        assertFalse(r.wakeDue(2100));
        assertFalse(r.idleDue());
        r.key();
        assertTrue(r.idleDue());
        r.shown();
        assertFalse(r.idleDue());
    }

    @Test
    public void wakeExpiresWhenHomeIsNotInFrontOrAKeyComesFirst() {
        GreetingRule r = new GreetingRule(GreetingRule.ALWAYS);
        r.wake(1000);
        assertFalse(r.wakeDue(11_001));
        r.wake(20_000);
        r.key();
        assertFalse(r.wakeDue(20_100));
    }

    @Test
    public void levels() {
        GreetingRule off = new GreetingRule(GreetingRule.OFF);
        off.wake(0);
        assertFalse(off.wakeDue(1));
        assertFalse(off.idleDue());
        GreetingRule wakeOnly = new GreetingRule(GreetingRule.ON_WAKE);
        wakeOnly.wake(0);
        assertTrue(wakeOnly.wakeDue(1));
        assertFalse(wakeOnly.idleDue());
    }

    @Test
    public void volumeInputsAndHomeKeepWorking() {
        assertTrue(GreetingRule.passes(24));    // volume up
        assertTrue(GreetingRule.passes(178));   // TV input
        assertTrue(GreetingRule.passes(243));   // HDMI 1
        assertTrue(GreetingRule.passes(3));     // Home
        assertFalse(GreetingRule.passes(23));   // OK
        assertFalse(GreetingRule.passes(4));    // Back
        assertFalse(GreetingRule.passes(20));   // Down
    }
}
