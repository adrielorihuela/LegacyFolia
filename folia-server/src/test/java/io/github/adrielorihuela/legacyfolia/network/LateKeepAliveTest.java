package io.github.adrielorihuela.legacyfolia.network;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.papermc.paper.util.KeepAlive;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The late keepalive reply of a client without a configuration phase. Letting too much through
 * would hide a real timeout; letting too little through kicks 1.8 players on their first login.
 */
class LateKeepAliveTest {

    @Test
    @DisplayName("the challenges pending at the hand-off are carried to the new listener")
    void pendingChallengesAreCarried() {
        final KeepAlive old = new KeepAlive();
        old.pendingKeepAlives.add(new KeepAlive.PendingKeepAlive(1L, 42L));
        old.pendingKeepAlives.add(new KeepAlive.PendingKeepAlive(2L, 43L));

        final KeepAlive copy = old.copyForListenerHandoff();

        assertTrue(copy.pendingKeepAlives.isEmpty(), "Paper's reset still holds");
        assertTrue(copy.handedOffChallenges.containsAll(Set.of(42L, 43L)));
    }

    @Test
    @DisplayName("a reply to a carried challenge is ignored once, with combat on")
    void aCarriedReplyIsForgivenOnce() {
        final Set<Long> carried = ConcurrentHashMap.newKeySet();
        carried.add(42L);

        assertTrue(LateKeepAlive.forgive(true, carried, 42L, "Bob"));
        assertFalse(LateKeepAlive.forgive(true, carried, 42L, "Bob"),
            "a second reply with the same id is a broken client and is kicked");
    }

    @Test
    @DisplayName("a reply to a challenge that was never sent is still kicked")
    void anUnknownReplyIsKicked() {
        final Set<Long> carried = ConcurrentHashMap.newKeySet();
        carried.add(42L);

        assertFalse(LateKeepAlive.forgive(true, carried, 7L, "Bob"));
    }

    @Test
    @DisplayName("with combat off nothing is forgiven: 26.3 with Paper")
    void combatOffFallsThrough() {
        final Set<Long> carried = ConcurrentHashMap.newKeySet();
        carried.add(42L);

        assertFalse(LateKeepAlive.forgive(false, carried, 42L, "Bob"));
        assertTrue(carried.contains(42L));
    }
}
