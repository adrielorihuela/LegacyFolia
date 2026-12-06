package io.github.adrielorihuela.legacyfolia.network;

import io.github.adrielorihuela.legacyfolia.combat.Combat;
import io.papermc.paper.util.KeepAlive;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * A keepalive reply that arrives after the configuration phase has ended, from a client that never
 * had one.
 *
 * <p>Paper drops the challenges still pending when the configuration listener hands the connection
 * to the play listener (#13712), and kicks a reply that matches nothing. A modern client answers a
 * configuration keepalive before it acknowledges the end of configuration, on the same stream, so
 * it never meets that rule. A client older than 1.20.2 (1.8 through ViaVersion, ViaBackwards and
 * ViaRewind) has no configuration phase: the proxy acknowledges the end of it for the client, and the
 * client's own answer to a keepalive sent a moment earlier reaches the play listener, where it was
 * kicked with "keepalive response without matching challenge" on about one first login in three.</p>
 *
 * <p>The challenges pending at the hand-off are carried over here, and one reply to each of them is
 * let through without measuring it. Anything else is still kicked, exactly as Paper does. With
 * {@code combat.enabled = false} nothing is let through, which is 26.3 with Paper.</p>
 */
public final class LateKeepAlive {

    private static final Logger LOGGER = LogManager.getLogger("LegacyFolia");

    private LateKeepAlive() {
    }

    /**
     * Remembers the challenges still pending when a listener hands the connection on.
     *
     * @param from the old listener's keepalive state
     * @param to   the copy the new listener gets
     */
    public static void carry(final KeepAlive from, final KeepAlive to) {
        for (final KeepAlive.PendingKeepAlive pending : from.pendingKeepAlives) {
            to.handedOffChallenges.add(pending.challengeId());
        }
    }

    /**
     * Whether a reply that matched no pending challenge answers one sent before the hand-off, and so
     * is ignored instead of kicked. Each carried challenge is forgiven once.
     *
     * @param keepAlive the new listener's keepalive state
     * @param id        the id in the reply
     * @param player    who sent it, for the log
     * @return true to ignore the reply, false to let Paper kick
     */
    public static boolean forgive(final KeepAlive keepAlive, final long id, final String player) {
        return forgive(Combat.config().enabled(), keepAlive.handedOffChallenges, id, player);
    }

    static boolean forgive(final boolean enabled, final Set<Long> carried, final long id,
                           final String player) {
        if (!enabled || !carried.remove(id)) {
            return false;
        }
        LOGGER.info("Ignoring {}'s late keepalive response ({}) to a challenge sent before configuration ended",
            player, id);
        return true;
    }
}
