package com.foxenstudio.perfectparry.command;

import com.foxenstudio.perfectparry.config.ParryConfigManager;
import com.foxenstudio.perfectparry.dummy.DummyDifficulty;
import com.foxenstudio.perfectparry.dummy.ModEntities;
import com.foxenstudio.perfectparry.dummy.ParryDummyEntity;
import com.foxenstudio.perfectparry.effect.ModStatusEffects;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * Testing dummy commands:
 * <pre>
 * /pp dummy summon
 * /pp dummy remove
 * /pp dummy difficulty easy|normal|hard
 * /pp effect give <targets> [seconds]
 * /pp effect clear <targets>
 * /pp config reload
 * </pre>
 * All commands require permission level 2 (game master / operator).
 */
public final class PerfectParryCommands {
    private static final int REQUIRED_PERMISSION_LEVEL = 2;
    private static final double DUMMY_SEARCH_RADIUS = 64.0;

    private PerfectParryCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(buildRoot()));
    }

    private static LiteralArgumentBuilder<ServerCommandSource> buildRoot() {
        return CommandManager.literal("pp")
                .requires(source -> source.hasPermissionLevel(REQUIRED_PERMISSION_LEVEL))
                .then(CommandManager.literal("dummy")
                        .then(CommandManager.literal("summon")
                                .executes(PerfectParryCommands::summonDummy))
                        .then(CommandManager.literal("remove")
                                .executes(PerfectParryCommands::removeDummy))
                        .then(CommandManager.literal("difficulty")
                                .then(CommandManager.literal("easy")
                                        .executes(context -> setDifficulty(context.getSource(), DummyDifficulty.EASY)))
                                .then(CommandManager.literal("normal")
                                        .executes(context -> setDifficulty(context.getSource(), DummyDifficulty.NORMAL)))
                                .then(CommandManager.literal("hard")
                                        .executes(context -> setDifficulty(context.getSource(), DummyDifficulty.HARD)))))
                .then(CommandManager.literal("effect")
                        .then(CommandManager.literal("give")
                                .then(CommandManager.argument("targets", EntityArgumentType.players())
                                        .executes(context -> giveEffect(context, 5.0F))
                                        .then(CommandManager.argument("seconds", FloatArgumentType.floatArg(0.05F, 3600.0F))
                                                .executes(context -> giveEffect(context,
                                                        FloatArgumentType.getFloat(context, "seconds"))))))
                        .then(CommandManager.literal("clear")
                                .then(CommandManager.argument("targets", EntityArgumentType.players())
                                        .executes(PerfectParryCommands::clearEffect))))
                .then(CommandManager.literal("config")
                        .then(CommandManager.literal("reload")
                                .executes(PerfectParryCommands::reloadConfig)));
    }

    private static int summonDummy(com.mojang.brigadier.context.CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("Only a player can summon a Perfect Parry dummy."));
            return 0;
        }

        ServerWorld world = player.getServerWorld();
        Vec3d look = player.getRotationVector();
        Vec3d horizontal = new Vec3d(look.x, 0.0, look.z);
        if (horizontal.lengthSquared() < 1.0E-3) {
            horizontal = new Vec3d(0.0, 0.0, 1.0);
        }
        horizontal = horizontal.normalize();

        double x = player.getX() + horizontal.x * 2.0;
        double z = player.getZ() + horizontal.z * 2.0;
        float yaw = player.getYaw() + 180.0F;

        ParryDummyEntity dummy = new ParryDummyEntity(ModEntities.PARRY_DUMMY, world);

        // Try in front of the player at the player's height, then one block above, then at the player.
        boolean placed = false;
        for (double dy : new double[]{0.0, 1.0}) {
            dummy.refreshPositionAndAngles(x, player.getY() + dy, z, yaw, 0.0F);
            if (world.isSpaceEmpty(dummy)) {
                placed = true;
                break;
            }
        }
        if (!placed) {
            dummy.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), yaw, 0.0F);
        }
        dummy.setYaw(yaw);
        dummy.setHeadYaw(yaw);
        dummy.setBodyYaw(yaw);
        dummy.setDifficulty(ParryConfigManager.get().dummyDefaultDifficulty);

        if (!world.spawnEntity(dummy)) {
            source.sendError(Text.literal("Could not summon the Perfect Parry dummy here."));
            return 0;
        }

        source.sendFeedback(() -> Text.literal("Summoned Perfect Parry dummy (difficulty: "
                + dummy.getDifficulty().getId() + ")."), true);
        return 1;
    }

    private static int removeDummy(com.mojang.brigadier.context.CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();

        List<ParryDummyEntity> dummies;
        if (source.getEntity() != null) {
            ParryDummyEntity nearest = findNearestDummy(source, world);
            dummies = nearest == null ? List.of() : List.of(nearest);
        } else {
            // Console / command blocks: remove every loaded dummy in the command's world.
            Box all = new Box(-2.9E7, -2048.0, -2.9E7, 2.9E7, 2048.0, 2.9E7);
            dummies = world.getEntitiesByClass(ParryDummyEntity.class, all, entity -> entity.isAlive());
        }

        if (dummies.isEmpty()) {
            source.sendError(Text.literal("No Perfect Parry dummy found within " + (int) DUMMY_SEARCH_RADIUS + " blocks."));
            return 0;
        }

        int removed = 0;
        for (ParryDummyEntity dummy : dummies) {
            if (!dummy.isRemoved()) {
                dummy.discard();
                removed++;
            }
        }

        int count = removed;
        source.sendFeedback(() -> Text.literal("Removed " + count + " Perfect Parry dummy" + (count == 1 ? "" : "ies") + "."), true);
        return removed;
    }

    private static int setDifficulty(ServerCommandSource source, DummyDifficulty difficulty) {
        ParryDummyEntity dummy = findNearestDummy(source, source.getWorld());
        if (dummy == null) {
            source.sendError(Text.literal("No Perfect Parry dummy found within " + (int) DUMMY_SEARCH_RADIUS + " blocks."));
            return 0;
        }
        dummy.setDifficulty(difficulty);
        source.sendFeedback(() -> Text.literal("Perfect Parry dummy difficulty set to " + difficulty.getId() + "."), true);
        return 1;
    }

    private static int giveEffect(CommandContext<ServerCommandSource> context, float seconds) throws CommandSyntaxException {
        if (!ParryConfigManager.get().stunEffectEnabled) {
            context.getSource().sendError(Text.literal("The Stunned effect is disabled in the Perfect Parry config (stunEffectEnabled = false)."));
            return 0;
        }
        Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(context, "targets");
        int ticks = Math.max(1, Math.round(seconds * 20.0F));
        for (ServerPlayerEntity player : targets) {
            player.addStatusEffect(new StatusEffectInstance(ModStatusEffects.STUNNED, ticks, 0, false, true, true));
        }
        context.getSource().sendFeedback(() -> Text.literal("Gave Stunned for "
                + String.format(java.util.Locale.ROOT, "%.1f", seconds) + " s to " + targets.size() + " player(s)."), true);
        return targets.size();
    }

    private static int clearEffect(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        Collection<ServerPlayerEntity> targets = EntityArgumentType.getPlayers(context, "targets");
        for (ServerPlayerEntity player : targets) {
            player.removeStatusEffect(ModStatusEffects.STUNNED);
        }
        context.getSource().sendFeedback(() -> Text.literal("Cleared Stunned from " + targets.size() + " player(s)."), true);
        return targets.size();
    }

    private static int reloadConfig(com.mojang.brigadier.context.CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ParryConfigManager.reload();
        source.sendFeedback(() -> Text.literal("Perfect Parry configuration reloaded and synchronized."), true);
        return 1;
    }

    private static ParryDummyEntity findNearestDummy(ServerCommandSource source, ServerWorld world) {
        Vec3d position = source.getPosition();
        List<ParryDummyEntity> candidates = world.getEntitiesByClass(ParryDummyEntity.class,
                new Box(position, position).expand(DUMMY_SEARCH_RADIUS), entity -> entity.isAlive());
        return candidates.stream()
                .min(Comparator.comparingDouble(dummy -> dummy.squaredDistanceTo(position)))
                .orElse(null);
    }
}
