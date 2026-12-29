package net.finnigan.tommemod.village;

import net.finnigan.tommemod.TommeMod;
import net.finnigan.tommemod.config.ModConfig;
import net.finnigan.tommemod.entity.custom.ElderVillagerEntity;
import net.finnigan.tommemod.entity.custom.WarriorVillagerEntity;
import net.finnigan.tommemod.village.buildings.BuildingPurpose;
import net.finnigan.tommemod.village.buildings.VillageBuildings;
import net.finnigan.tommemod.villager.ModVillagers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Everyday village life that isn't any one building's job:
 *
 * <ul>
 *   <li><b>Morale</b> (see {@link VillageMorale}) - worked out from how the village's villagers are
 *       doing every ten seconds, and applied as a walking speed.</li>
 *   <li><b>Staying home</b> - on a miserable day some villagers don't go to work.</li>
 *   <li><b>Breaks</b> - at the afternoon gathering villagers make for the Well or the Chapel.</li>
 *   <li><b>Workplaces</b> - Librarians work in the village's Library, squires in its Smithy.</li>
 *   <li><b>Knowledge</b> - the village's Library produces it, faster with Librarians at work in it.</li>
 *   <li><b>Trade income</b> - the upgrade tree's Market Day and Trade Guild pay into the bank each morning.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = TommeMod.MOD_ID)
public final class VillageLifeHandler {

    /** Steering - getting villagers where they should be - runs this often. */
    private static final int STEER_INTERVAL = 40;
    /** Morale, knowledge and income run this often. */
    private static final int PASS_INTERVAL = 200;
    private static final long DAY = 24000L;

    // Morale per pass, as the average over the village's villagers of what each is going through.
    private static final double LIT_AT_NIGHT = 0.15;
    private static final double DARK_AT_NIGHT = -0.2;
    private static final double ASLEEP = 0.15;
    private static final double CHASED = -0.8;
    private static final double AT_GATHERING = 0.12;
    /** Per pass for the whole village while its bank is comfortably full. */
    private static final double BANK_COMFORT = 0.1;
    private static final long BANK_COMFORT_EMERALDS = 64;
    /** One villager hurt by a mob. */
    private static final double HURT_BY_MOB = -0.5;
    /** A raid beaten. */
    private static final double RAID_WON = 15;

    private static final double GATHERING_REACH = 10;
    private static final double WORKPLACE_REACH = 10;
    private static final int DARK = 3;
    private static final int LIT = 8;

    private static final UUID SPEED_MODIFIER = UUID.fromString("6c2a9e3d-7f41-4b8a-9d55-3e1f0b2c7a91");
    private static final String SKIP_ROLLED_KEY = "TommeSkipRolledDay";

    /** Knowledge earned but not yet a whole point, per village. */
    private static final Map<UUID, Double> KNOWLEDGE_PROGRESS = new HashMap<>();
    /** When each village last had a raid victory counted, so a hero effect on five players counts once. */
    private static final Map<UUID, Long> RAID_COUNTED = new HashMap<>();

    private VillageLifeHandler() {
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        if (server == null) return;
        int tick = server.getTickCount();
        boolean pass = tick % PASS_INTERVAL == 0;
        if (tick % STEER_INTERVAL != 0) return;

        for (ServerLevel level : server.getAllLevels()) {
            VillageManager manager = VillageManager.get(level);
            Map<UUID, List<Villager>> byVillage = new HashMap<>();
            for (Villager v : level.getEntities(EntityTypeTest.forClass(Villager.class), v -> v.isAlive() && !v.isBaby())) {
                manager.resolveVillage(level, v.blockPosition())
                        .ifPresent(id -> byVillage.computeIfAbsent(id, k -> new ArrayList<>()).add(v));
            }
            for (Map.Entry<UUID, List<Villager>> e : byVillage.entrySet()) {
                steer(level, e.getKey(), e.getValue());
                if (pass) passFor(level, manager, e.getKey(), e.getValue());
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        KNOWLEDGE_PROGRESS.clear();
        RAID_COUNTED.clear();
    }

    // ---- Steering ----

    private static void steer(ServerLevel level, UUID village, List<Villager> villagers) {
        VillageBuildings data = VillageBuildings.get(level);
        for (Villager v : villagers) {
            // Builders keep their own hours, set by the sites they're working on.
            if (v.isSleeping() || v.getVillagerData().getProfession() == ModVillagers.BUILDER.get()) continue;
            var brain = v.getBrain();
            if (brain.isActive(Activity.WORK)) {
                if (VillageMorale.isSkippingWork(v)) {
                    brain.getMemory(MemoryModuleType.HOME).filter(h -> h.dimension() == level.dimension())
                            .map(GlobalPos::pos)
                            .ifPresent(home -> goTo(v, home, 2));
                    continue;
                }
                VillageBuildings.Building workplace = workplaceFor(level, data, village, v.getVillagerData().getProfession());
                if (workplace != null && !near(v, workplace, WORKPLACE_REACH)) goTo(v, workplace.centre(), 3);
            } else if (brain.isActive(Activity.MEET)) {
                VillageBuildings.Building spot = nearest(level, data, village, BuildingPurpose.GATHERING, v.blockPosition());
                if (spot != null && !near(v, spot, 4)) goTo(v, spot.centre(), 3);
            }
        }
    }

    /** Where a villager of this profession works, if the village has the building for it. */
    @Nullable
    private static VillageBuildings.Building workplaceFor(ServerLevel level, VillageBuildings data, UUID village, VillagerProfession profession) {
        if (profession == VillagerProfession.LIBRARIAN) return knowledgeLibrary(level, village);
        if (isSquire(profession)) {
            List<VillageBuildings.Building> smithies = data.standing(level, village, BuildingPurpose.SMITHY);
            return smithies.isEmpty() ? null : smithies.get(0);
        }
        return null;
    }

    public static boolean isSquire(VillagerProfession profession) {
        return profession == VillagerProfession.ARMORER || profession == VillagerProfession.WEAPONSMITH
                || profession == VillagerProfession.FLETCHER || profession == VillagerProfession.CLERIC;
    }

    /** The one Library in the village that produces knowledge - the first built that still stands. */
    @Nullable
    public static VillageBuildings.Building knowledgeLibrary(ServerLevel level, UUID village) {
        List<VillageBuildings.Building> libraries = VillageBuildings.get(level).standing(level, village, BuildingPurpose.LIBRARY);
        return libraries.isEmpty() ? null : libraries.get(0);
    }

    @Nullable
    private static VillageBuildings.Building nearest(ServerLevel level, VillageBuildings data, UUID village, String purpose, BlockPos from) {
        VillageBuildings.Building best = null;
        double bestDist = Double.MAX_VALUE;
        for (VillageBuildings.Building b : data.standing(level, village, purpose)) {
            double d = b.centre().distSqr(from);
            if (d < bestDist) {
                bestDist = d;
                best = b;
            }
        }
        return best;
    }

    private static boolean near(LivingEntity e, VillageBuildings.Building b, double reach) {
        return AABB.of(b.bounds).inflate(reach).contains(e.position());
    }

    private static void goTo(Villager v, BlockPos pos, int closeEnough) {
        v.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(pos, 0.5F, closeEnough));
    }

    // ---- Every ten seconds: morale, speed, staying home, knowledge, income ----

    private static void passFor(ServerLevel level, VillageManager manager, UUID village, List<Villager> villagers) {
        VillageBuildings data = VillageBuildings.get(level);
        List<VillageBuildings.Building> gatherings = data.standing(level, village, BuildingPurpose.GATHERING);
        boolean night = level.isNight();

        double total = 0;
        for (Villager v : villagers) {
            double feel = 0;
            if (v.getBrain().isActive(Activity.PANIC)) feel += CHASED;
            if (night) {
                if (v.isSleeping()) {
                    feel += ASLEEP;
                } else {
                    int light = level.getBrightness(LightLayer.BLOCK, v.blockPosition());
                    if (light >= LIT) feel += LIT_AT_NIGHT;
                    else if (light <= DARK) feel += DARK_AT_NIGHT;
                }
            }
            for (VillageBuildings.Building g : gatherings) {
                if (near(v, g, GATHERING_REACH)) {
                    feel += AT_GATHERING;
                    break;
                }
            }
            total += feel;
        }
        double change = villagers.isEmpty() ? 0 : total / villagers.size();
        if (data.hasBank(level, village) && manager.wealth(village) >= BANK_COMFORT_EMERALDS) change += BANK_COMFORT;
        manager.addMorale(village, change);

        double morale = manager.getMorale(village);
        long day = level.getDayTime() / DAY;
        for (Villager v : villagers) {
            applySpeed(v, morale);
            rollStayHome(level, v, morale, day);
        }
        for (WarriorVillagerEntity w : level.getEntitiesOfClass(WarriorVillagerEntity.class, areaOf(level, manager, village),
                w -> village.equals(w.getVillageId()))) {
            applySpeed(w, morale);
        }

        produceKnowledge(level, manager, village, morale);
        payIncome(level, manager, village, day);
    }

    private static AABB areaOf(ServerLevel level, VillageManager manager, UUID village) {
        VillageRegion region = manager.resolveVillageRegion(level, village);
        return new AABB(region.anchor()).inflate(region.radius());
    }

    private static void applySpeed(PathfinderMob mob, double morale) {
        AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        double bonus = VillageMorale.speedFactor(morale) - 1;
        AttributeModifier existing = speed.getModifier(SPEED_MODIFIER);
        if (existing != null && existing.getAmount() == bonus) return;
        if (existing != null) speed.removeModifier(SPEED_MODIFIER);
        if (bonus != 0) {
            speed.addTransientModifier(new AttributeModifier(SPEED_MODIFIER, "Village morale", bonus, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    /** Once a day, a villager in a miserable village may decide to stay home from work. */
    private static void rollStayHome(ServerLevel level, Villager v, double morale, long day) {
        var tag = v.getPersistentData();
        if (tag.contains(SKIP_ROLLED_KEY) && tag.getLong(SKIP_ROLLED_KEY) == day) return;
        tag.putLong(SKIP_ROLLED_KEY, day);
        if (morale >= VillageMorale.SKIP_WORK_BELOW) return;
        double chance = (VillageMorale.SKIP_WORK_BELOW - morale) / VillageMorale.SKIP_WORK_BELOW * ModConfig.MORALE_SKIP_WORK_CHANCE.get();
        if (level.getRandom().nextDouble() < chance) VillageMorale.markSkipping(v, day);
    }

    private static void produceKnowledge(ServerLevel level, VillageManager manager, UUID village, double morale) {
        VillageBuildings.Building library = knowledgeLibrary(level, village);
        if (library == null) return;
        long librarians = level.getEntitiesOfClass(Villager.class, AABB.of(library.bounds).inflate(WORKPLACE_REACH),
                v -> v.isAlive() && v.getVillagerData().getProfession() == VillagerProfession.LIBRARIAN
                        && v.getBrain().isActive(Activity.WORK) && !VillageMorale.isSkippingWork(v)).size();
        double perPass = ModConfig.LIBRARY_KNOWLEDGE_PER_MINUTE.get() * (1 + librarians) * PASS_INTERVAL / 1200.0
                * VillageMorale.workFactor(morale);
        double progress = KNOWLEDGE_PROGRESS.getOrDefault(village, 0.0) + perPass;
        long whole = (long) progress;
        if (whole > 0) manager.addKnowledge(village, whole);
        KNOWLEDGE_PROGRESS.put(village, progress - whole);
    }

    private static void payIncome(ServerLevel level, VillageManager manager, UUID village, long day) {
        if (manager.getIncomeDay(village) >= day) return;
        manager.setIncomeDay(village, day);
        int income = (manager.hasNode(village, VillageUpgradeTree.MARKET_DAY) ? VillageUpgradeTree.MARKET_DAY_INCOME : 0)
                + (manager.hasNode(village, VillageUpgradeTree.TRADE_GUILD) ? VillageUpgradeTree.TRADE_GUILD_INCOME : 0);
        if (income > 0 && VillageBuildings.get(level).hasBank(level, village)) manager.bankDeposit(village, Items.EMERALD, income);
    }

    // ---- Events ----

    /** One of the village's own hurt by a mob - not a player; that is reputation's business. */
    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        if (!(victim instanceof Villager || victim instanceof WarriorVillagerEntity || victim instanceof ElderVillagerEntity)) return;
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker) || attacker instanceof ServerPlayer) return;
        if (attacker instanceof Villager || attacker instanceof WarriorVillagerEntity) return;
        VillageManager manager = VillageManager.get(level);
        manager.resolveVillage(level, victim.blockPosition()).ifPresent(v -> manager.addMorale(v, HURT_BY_MOB));
    }

    /** A raid beaten: vanilla hands every hero the Hero of the Village effect. */
    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Added event) {
        if (event.getEffectInstance().getEffect() != MobEffects.HERO_OF_THE_VILLAGE) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        VillageManager manager = VillageManager.get(level);
        manager.resolveVillage(level, player.blockPosition()).ifPresent(village -> {
            Long last = RAID_COUNTED.get(village);
            long now = level.getGameTime();
            if (last != null && now - last < 1200) return;
            RAID_COUNTED.put(village, now);
            manager.addMorale(village, RAID_WON);
        });
    }

    /** Reputation lost with a village costs it a little morale too. Called by ReputationEvents. */
    public static void onReputationChange(ServerLevel level, UUID village, int delta) {
        if (delta < 0) VillageManager.get(level).addMorale(village, delta * ModConfig.MORALE_PER_REPUTATION.get());
    }
}
