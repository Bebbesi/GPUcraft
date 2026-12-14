package com.oalgocraft.core.progression;

import com.oalgocraft.core.network.AgeStatePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server-authoritative player Age stored in the shared scoreboard objective. */
public final class AgeState {
    public static final String OBJECTIVE_NAME = "oalgo_age";
    public static final int MIN_AGE = 1;
    public static final int MAX_AGE = 16;

    private AgeState() {
    }

    public static Objective ensureObjective(MinecraftServer server) {
        Scoreboard scoreboard = server.getScoreboard();
        Objective objective = scoreboard.getObjective(OBJECTIVE_NAME);
        if (objective == null) {
            objective = scoreboard.addObjective(OBJECTIVE_NAME, ObjectiveCriteria.DUMMY,
                    Component.literal("OalgoCraft Age"), RenderType.INTEGER, false, null);
        }
        return objective;
    }

    public static int getAge(ServerPlayer player) {
        ScoreAccess score = player.level().getServer().getScoreboard()
                .getOrCreatePlayerScore(player, ensureObjective(player.level().getServer()));
        int age = score.get();
        if (age < MIN_AGE || age > MAX_AGE) {
            score.set(MIN_AGE);
            return MIN_AGE;
        }
        return age;
    }

    public static int setAge(ServerPlayer player, int requestedAge, boolean announce) {
        int age = Math.max(MIN_AGE, Math.min(MAX_AGE, requestedAge));
        player.level().getServer().getScoreboard().getOrCreatePlayerScore(player, ensureObjective(player.level().getServer())).set(age);
        PacketDistributor.sendToPlayer(player, new AgeStatePayload(age));
        if (announce) {
            player.sendSystemMessage(Component.literal("You have entered the " +
                    com.oalgocraft.core.rules.RulesManager.server().rules().ageName(age) + "."));
        }
        return age;
    }

    /** Quest rewards use this method so replaying an older reward cannot lower Age. */
    public static int unlock(ServerPlayer player, int requestedAge) {
        int target = Math.max(getAge(player), Math.max(MIN_AGE, Math.min(MAX_AGE, requestedAge)));
        return setAge(player, target, target > getAge(player));
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new AgeStatePayload(getAge(player)));
    }
}
