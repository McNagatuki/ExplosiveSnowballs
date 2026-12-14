package jp.snowbattle;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;
import net.minecraft.commands.arguments.EntityArgument;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod(ExplosiveSnowballs.ID)
public final class ExplosiveSnowballs {
    public static final String ID = "explosive_snowballs";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MARK = "ExplosiveSnowball";
    private static final ForgeConfigSpec SPEC;
    private static final double MAX_COOLDOWN_SECONDS = 60.0;
    private static final ForgeConfigSpec.DoubleValue CHANCE, POWER, COOLDOWN;
    private final ThrowCooldown throwCooldown = new ThrowCooldown();
    private static final int GAUGE_SEGMENTS = 20;
    private final Set<UUID> visibleGauges = new HashSet<>();
    private int gaugeTicks;
    private static final ForgeConfigSpec.BooleanValue FRIENDLY_FIRE, SELF_DAMAGE, BLOCK_DAMAGE;
    private static final ForgeConfigSpec.BooleanValue FRIENDLY_KNOCKBACK, SELF_KNOCKBACK;
    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT =
        DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ID);
    static {
        var b = new ForgeConfigSpec.Builder();
        CHANCE = b.comment("Probability per snowball from snow/snow blocks (0=normal, 1=explosive)").defineInRange("explosiveChance", 1.0, 0.0, 1.0);
        POWER = b.comment("Vanilla explosion radius parameter: TNT=4, creeper=3").defineInRange("explosionPower", 3.0, 0.1, 16.0);
        COOLDOWN = b.comment("Minimum seconds between explosive snowball throws per player (0 = disabled)")
            .defineInRange("cooldown", 1.0, 0.0, MAX_COOLDOWN_SECONDS);
        FRIENDLY_FIRE = b.comment("Allow direct explosion damage to players on the thrower's scoreboard team (vanilla PvP/team rules still apply)").define("friendlyFire", false);
        FRIENDLY_KNOCKBACK = b.comment("Allow teammate explosion knockback when friendlyFire is false; ignored when friendlyFire is true").define("friendlyKnockback", false);
        SELF_DAMAGE = b.comment("Allow direct self explosion damage").define("selfDamage", true);
        SELF_KNOCKBACK = b.comment("Allow self explosion knockback when selfDamage is false; ignored when selfDamage is true").define("selfKnockback", true);
        BLOCK_DAMAGE = b.define("blockDamage", false);
        SPEC = b.build();
        LOOT.register("snow_drops", () -> SnowDrops.CODEC);
    }
    public ExplosiveSnowballs() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SPEC);
        LOOT.register(FMLJavaModLoadingContext.get().getModEventBus());
        MinecraftForge.EVENT_BUS.register(this);
    }
    private static ItemStack explosive(int count) {
        ItemStack stack = new ItemStack(Items.SNOWBALL, count);
        stack.getOrCreateTag().putBoolean(MARK, true);
        stack.setHoverName(Component.literal("爆発する雪玉").withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        return stack;
    }
    private static boolean marked(ItemStack stack) {
        return stack.is(Items.SNOWBALL) && stack.hasTag() && stack.getTag().getBoolean(MARK);
    }
    // Reject the use before vanilla SnowballItem.use spawns or consumes a snowball.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void beforeThrow(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !marked(event.getItemStack())) return;
        long remaining = throwCooldown.remaining(player.getUUID(), System.nanoTime(), COOLDOWN.get());
        if (remaining <= 0) return;
        event.setCancellationResult(InteractionResult.FAIL);
        event.setCanceled(true);
        // An unmodified client predicts item consumption. Correct only the used inventory slot.
        int slot = event.getHand() == InteractionHand.MAIN_HAND
            ? player.getInventory().selected : Inventory.SLOT_OFFHAND;
        player.connection.send(new ClientboundContainerSetSlotPacket(
            ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, slot, event.getItemStack().copy()));
        showGauge(player, remaining, COOLDOWN.get());
    }
    // Record a new server-side projectile, rather than every right click.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void recordThrow(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel) || event.loadedFromDisk()
                || !(event.getEntity() instanceof Snowball ball) || !marked(ball.getItem())
                || !(ball.getOwner() instanceof ServerPlayer player)) return;
        long now = System.nanoTime();
        throwCooldown.record(player.getUUID(), now);
        refreshGauge(player, now, COOLDOWN.get());
    }
    // Refresh the action bar throughout the cooldown, even when the player is not clicking.
    @SubscribeEvent
    public void tickGauge(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (throwCooldown.lastThrows.isEmpty() && visibleGauges.isEmpty()) return;
        if (++gaugeTicks < 2) return;
        gaugeTicks = 0;
        long now = System.nanoTime();
        double seconds = COOLDOWN.get();
        // The history is retained up to the maximum cooldown, allowing live config changes.
        throwCooldown.prune(now);
        var players = event.getServer().getPlayerList();
        for (UUID id : throwCooldown.lastThrows.keySet()) {
            ServerPlayer player = players.getPlayer(id);
            if (player != null) refreshGauge(player, now, seconds);
        }
        // A history entry may have been pruned before its final display update.
        visibleGauges.removeIf(id -> {
            ServerPlayer player = players.getPlayer(id);
            if (player == null) return true;
            if (throwCooldown.lastThrows.containsKey(id)) return false;
            player.displayClientMessage(Component.empty(), true);
            return true;
        });
    }
    private void refreshGauge(ServerPlayer player, long now, double seconds) {
        long remaining = throwCooldown.remaining(player.getUUID(), now, seconds);
        if (remaining > 0) {
            showGauge(player, remaining, seconds);
        } else if (visibleGauges.remove(player.getUUID())) {
            player.displayClientMessage(Component.empty(), true);
        }
    }
    private void showGauge(ServerPlayer player, long remaining, double seconds) {
        int filled = ThrowCooldown.gaugeSegments(remaining, seconds);
        var message = Component.literal("爆発する雪玉  ").withStyle(ChatFormatting.WHITE)
            .append(Component.literal("■".repeat(filled)).withStyle(ChatFormatting.RED))
            .append(Component.literal("■".repeat(GAUGE_SEGMENTS - filled)).withStyle(ChatFormatting.DARK_GRAY))
            .append(Component.literal(String.format(Locale.ROOT, "  %.1f 秒", ThrowCooldown.displaySeconds(remaining)))
                .withStyle(ChatFormatting.WHITE));
        player.displayClientMessage(message, true);
        visibleGauges.add(player.getUUID());
    }
    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        // Forget only the display state; the actual throw history survives reconnects.
        visibleGauges.remove(event.getEntity().getUUID());
    }
    @SubscribeEvent
    public void clearCooldowns(ServerStoppedEvent event) {
        throwCooldown.clear();
        visibleGauges.clear();
        gaugeTicks = 0;
    }
    // Only server-thread events use this map. No disk writes for throws.
    static final class ThrowCooldown {
        private static final long NANOS_PER_SECOND = 1_000_000_000L;
        private static final long RETENTION = (long) (MAX_COOLDOWN_SECONDS * NANOS_PER_SECOND);
        private final Map<UUID, Long> lastThrows = new HashMap<>();
        private Long lastPrune;

        long remaining(UUID player, long now, double seconds) {
            if (seconds <= 0.0) return 0L;
            Long previous = lastThrows.get(player);
            if (previous == null) return 0L;
            long duration = (long) Math.ceil(seconds * NANOS_PER_SECOND);
            return Math.max(0L, duration - (now - previous));
        }
        void record(UUID player, long now) {
            prune(now);
            lastThrows.put(player, now);
        }
        void prune(long now) {
            // Prune expired entries at most once per minute.
            if (lastPrune == null || now - lastPrune >= RETENTION) {
                lastThrows.values().removeIf(previous -> now - previous >= RETENTION);
                lastPrune = now;
            }
        }
        static int gaugeSegments(long remaining, double seconds) {
            if (remaining <= 0 || seconds <= 0) return 0;
            long duration = (long) Math.ceil(seconds * NANOS_PER_SECOND);
            return Math.max(1, Math.min(GAUGE_SEGMENTS,
                (int) Math.ceil((double) remaining * GAUGE_SEGMENTS / duration)));
        }
        static double displaySeconds(long remaining) {
            return ((remaining + 99_999_999L) / 100_000_000L) / 10.0;
        }
        void clear() {
            lastThrows.clear();
            lastPrune = null;
        }
    }
    @SubscribeEvent
    public void impact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof Snowball ball) || !(ball.level() instanceof ServerLevel level)
                || !marked(ball.getItem()) || event.getRayTraceResult().getType() == HitResult.Type.MISS) return;
        var pos = event.getRayTraceResult().getLocation();
        event.setCanceled(true);
        // Explicit vanilla player-explosion damage source preserves attacker attribution.
        level.explode(ball, level.damageSources().explosion(ball, ball.getOwner()), null,
            pos.x, pos.y, pos.z, POWER.get().floatValue(), false,
            BLOCK_DAMAGE.get() ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        ball.discard();
    }
    // Three supported modes: normal explosion, knockback only, or no direct effect.
    private enum BlastEffect {
        NORMAL, KNOCKBACK_ONLY, NONE
    }
    private static BlastEffect blastEffect(boolean damage, boolean knockback) {
        if (damage) return BlastEffect.NORMAL;
        return knockback ? BlastEffect.KNOCKBACK_ONLY : BlastEffect.NONE;
    }
    private static BlastEffect effectFor(Entity owner, Entity target) {
        if (owner == null) return BlastEffect.NORMAL;
        // Self takes precedence over teammate settings, even on a scoreboard team.
        if (owner == target) return blastEffect(SELF_DAMAGE.get(), SELF_KNOCKBACK.get());
        if (target instanceof ServerPlayer && owner.getTeam() != null && owner.isAlliedTo(target)) {
            return blastEffect(FRIENDLY_FIRE.get(), FRIENDLY_KNOCKBACK.get());
        }
        return BlastEffect.NORMAL;
    }
    @SubscribeEvent
    public void detonate(ExplosionEvent.Detonate event) {
        if (!(event.getExplosion().getDirectSourceEntity() instanceof Snowball ball) || !marked(ball.getItem())) return;
        Entity owner = ball.getOwner();
        if (owner == null) return;
        // Remove only fully protected targets. Vanilla never applies or sends their blast velocity.
        event.getAffectedEntities().removeIf(target -> effectFor(owner, target) == BlastEffect.NONE);
    }
    @SubscribeEvent
    public void preventProtectedExplosionDamage(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide) return;
        var source = event.getSource();
        if (!source.is(DamageTypeTags.IS_EXPLOSION)) return;
        if (!(source.getDirectEntity() instanceof Snowball ball) || !marked(ball.getItem())) return;
        Entity owner = ball.getOwner();
        if (owner == null || source.getEntity() != owner) return;
        // Cancel direct damage only; leave vanilla explosion velocity and packet handling intact.
        if (effectFor(owner, event.getEntity()) != BlastEffect.NORMAL) event.setCanceled(true);
    }
    @SubscribeEvent
    public void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("explosivesnowball").requires(s -> s.hasPermission(2))
            .then(Commands.literal("config")
                .executes(ctx -> showConfig(ctx.getSource()))
                .then(Commands.literal("list").executes(ctx -> showConfig(ctx.getSource())))
                .then(doubleSetting("explosiveChance", CHANCE, 0.0, 1.0))
                .then(doubleSetting("explosionPower", POWER, 0.1, 16.0))
                .then(doubleSetting("cooldown", COOLDOWN, 0.0, MAX_COOLDOWN_SECONDS))
                .then(booleanSetting("friendlyFire", FRIENDLY_FIRE))
                .then(booleanSetting("friendlyKnockback", FRIENDLY_KNOCKBACK))
                .then(booleanSetting("selfDamage", SELF_DAMAGE))
                .then(booleanSetting("selfKnockback", SELF_KNOCKBACK))
                .then(booleanSetting("blockDamage", BLOCK_DAMAGE)))
            .then(Commands.literal("give").then(Commands.argument("targets", EntityArgument.players())
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 2304)).executes(ctx -> {
                    int count = IntegerArgumentType.getInteger(ctx, "count");
                    var targets = EntityArgument.getPlayers(ctx, "targets");
                    for (ServerPlayer p : targets) {
                        int remaining = count;
                        while (remaining > 0) {
                            int n = Math.min(16, remaining);
                            ItemStack stack = explosive(n);
                            p.getInventory().add(stack);
                            if (!stack.isEmpty()) p.drop(stack, false);
                            remaining -= n;
                        }
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal("爆発する雪玉を配布しました"), true);
                    return targets.size();
                })))));
    }
    private static int showConfig(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("[Explosive Snowballs] 現在の設定\n"
            + "explosiveChance = " + CHANCE.get() + "\n"
            + "explosionPower = " + POWER.get() + "\n"
            + "cooldown = " + COOLDOWN.get() + " (秒)\n"
            + "friendlyFire = " + FRIENDLY_FIRE.get() + "\n"
            + "friendlyKnockback = " + FRIENDLY_KNOCKBACK.get() + "\n"
            + "selfDamage = " + SELF_DAMAGE.get() + "\n"
            + "selfKnockback = " + SELF_KNOCKBACK.get() + "\n"
            + "blockDamage = " + BLOCK_DAMAGE.get()), false);
        return 1;
    }
    private static LiteralArgumentBuilder<CommandSourceStack> doubleSetting(
            String name, ForgeConfigSpec.DoubleValue config, double min, double max) {
        return Commands.literal(name)
            .executes(ctx -> showSetting(ctx.getSource(), name, config))
            .then(Commands.argument("value", DoubleArgumentType.doubleArg(min, max))
                .executes(ctx -> saveSetting(ctx.getSource(), name, config,
                    DoubleArgumentType.getDouble(ctx, "value"))));
    }
    private static LiteralArgumentBuilder<CommandSourceStack> booleanSetting(
            String name, ForgeConfigSpec.BooleanValue config) {
        return Commands.literal(name)
            .executes(ctx -> showSetting(ctx.getSource(), name, config))
            .then(Commands.argument("value", BoolArgumentType.bool())
                .executes(ctx -> saveSetting(ctx.getSource(), name, config,
                    BoolArgumentType.getBool(ctx, "value"))));
    }
    private static <T> int showSetting(CommandSourceStack source, String name,
            ForgeConfigSpec.ConfigValue<T> config) {
        source.sendSuccess(() -> Component.literal(name + " = " + config.get()), false);
        return 1;
    }
    private static <T> int saveSetting(CommandSourceStack source, String name,
            ForgeConfigSpec.ConfigValue<T> config, T value) {
        if (value instanceof Double number && !Double.isFinite(number)) {
            source.sendFailure(Component.literal("有限の数値を指定してください。"));
            return 0;
        }
        T previous = config.get();
        try {
            config.set(value);
            config.save();
        } catch (RuntimeException failure) {
            LOGGER.error("Failed to save explosive snowball setting {}", name, failure);
            try {
                config.set(previous);
                config.save();
            } catch (RuntimeException rollbackFailure) {
                LOGGER.error("Failed to restore explosive snowball setting {}", name, rollbackFailure);
            }
            source.sendFailure(Component.literal("設定の保存に失敗しました。サーバーログと設定ファイルを確認してください。"));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(name + " : " + previous + " -> " + value
            + " (即時反映・保存済み)"), true);
        return 1;
    }
    public static final class SnowDrops extends LootModifier {
        public static final Codec<SnowDrops> CODEC = RecordCodecBuilder.create(i -> codecStart(i).apply(i, SnowDrops::new));
        public SnowDrops(LootItemCondition[] conditions) { super(conditions); }
        @Override protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
            BlockState state = context.getParamOrNull(LootContextParams.BLOCK_STATE);
            if (state == null || !(state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK))) return loot;
            ObjectArrayList<ItemStack> out = new ObjectArrayList<>();
            for (ItemStack stack : loot) {
                if (!stack.is(Items.SNOWBALL) || marked(stack)) { out.add(stack); continue; }
                int n = 0;
                for (int j = 0; j < stack.getCount(); j++) if (context.getRandom().nextDouble() < CHANCE.get()) n++;
                if (n > 0) out.add(explosive(n));
                if (n < stack.getCount()) { ItemStack normal = stack.copy(); normal.shrink(n); out.add(normal); }
            }
            return out;
        }
        @Override public Codec<? extends IGlobalLootModifier> codec() { return CODEC; }
    }
}
