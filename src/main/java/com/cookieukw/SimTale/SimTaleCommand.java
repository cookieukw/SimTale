package com.cookieukw.SimTale;

import com.cookieukw.SimTale.animals.WhiteCatManager;
import com.cookieukw.SimTale.config.SimTaleConfig;
import com.cookieukw.SimTale.config.SimTaleConfigManager;
import com.cookieukw.SimTale.core.Profession;
import com.cookieukw.SimTale.vehicles.CalhambequeGeometry;
import com.cookieukw.SimTale.vehicles.CalhambequeComponent;
import com.cookieukw.SimTale.vehicles.CalhambequeManager;
import com.cookieukw.SimTale.logic.PlayerGenderPage;
import com.cookieukw.SimTale.systems.FarmPostRegistry;
import com.cookieukw.SimTale.systems.FarmlandRegistry;
import com.cookieukw.SimTale.systems.SimTaleMarkerProvider;
import com.cookieukw.SimTale.core.SimNPCComponent;
import com.cookieukw.SimTale.core.SimNPCFactory;
import com.cookieukw.SimTale.db.SimNPCPersistence;
import com.cookieukw.SimTale.db.MerchantVisitData;
import com.cookieukw.SimTale.db.MerchantVisitPersistence;
import com.cookieukw.SimTale.logic.MerchantInteractionHelper;
import com.cookieukw.SimTale.logic.NPCInteractionPage;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import org.joml.Vector3d;

import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.command.system.CommandContext;
import com.hypixel.hytale.server.core.command.system.arguments.system.RequiredArg;
import com.hypixel.hytale.server.core.command.system.arguments.system.OptionalArg;
import com.hypixel.hytale.server.core.command.system.arguments.types.ArgTypes;
import com.hypixel.hytale.server.core.command.system.basecommands.AbstractPlayerCommand;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.component.RemoveReason;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.container.CombinedItemContainer;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import org.joml.Vector3i;
import javax.annotation.Nonnull;
import java.util.List;
import java.util.ArrayList;
import com.cookieukw.SimTale.systems.PlumbobSystem;
import com.cookieukw.SimTale.db.SimNPCData;
import com.cookieukw.SimTale.core.lifecycle.SimNPCRevival;
import com.cookieukw.SimTale.ai.RoutineAIComponent;
import com.cookieukw.SimTale.core.NeedsHelper;
import com.cookieukw.SimTale.core.SimPlayerComponent;
import java.util.UUID;

import com.cookieukw.SimTale.db.SimPlayerPersistence;
import com.cookieukw.SimTale.core.SimLog;
import com.cookieukw.SimTale.systems.NPCHungerHelper;
import com.cookieukw.SimTale.systems.NPCWorkHelper;
import com.cookieukw.SimTale.systems.RoutineAISystem;
import com.cookieukw.SimTale.systems.ConstructionPreviewManager;
import com.cookieukw.SimTale.core.WorldUtil;
import com.cookieukw.SimTale.core.ConstructionSiteComponent;
import com.cookieukw.SimTale.core.Rotation4;
import com.hypixel.hytale.logger.HytaleLogger;

import com.hypixel.hytale.server.core.modules.entity.component.PersistentModel;
import com.cookieukw.SimTale.systems.SeasonalCostumeHelper;

/**
 * Commands for the SimTale plugin.
 */
public class SimTaleCommand extends AbstractPlayerCommand {

    private static final SimLog SIM_LOGGER = SimLog.forClass(SimTaleCommand.class);

    public SimTaleCommand() {
        super("simtale", "SimTale plugin commands");
        this.setPermissionGroups("Adventure");
        
        // Register Hytale native subcommands
        this.addSubCommand(new SpawnSubCommand());
        this.addSubCommand(new InteractSubCommand());
        this.addSubCommand(new TpAllSubCommand());
        this.addSubCommand(new ClearAllSubCommand());
        this.addSubCommand(new ClearMerchantsSubCommand());
        this.addSubCommand(new ForceSpawnSubCommand());
        this.addSubCommand(new ForceSleepSubCommand());
        this.addSubCommand(new DiagnosticsCommands.DebugLogSubCommand());
        this.addSubCommand(new LifecycleCommands.ForcePregSubCommand());
        this.addSubCommand(new LifecycleCommands.ForceBirthSubCommand());
        this.addSubCommand(new LifecycleCommands.SetStageSubCommand());
        this.addSubCommand(new LifecycleCommands.ForceMarrySubCommand());
        this.addSubCommand(new DebugCommands.DebugBedsSubCommand());
        this.addSubCommand(new DebugCommands.GraveyardSubCommand());
        this.addSubCommand(new DebugCommands.PutDownSubCommand());
        this.addSubCommand(new DebugCommands.DebugChestsSubCommand());
        this.addSubCommand(new DebugCommands.DebugBathsSubCommand());
        this.addSubCommand(new DebugCommands.ForgetSubCommand());
        this.addSubCommand(new LifecycleCommands.PregnancySubCommand());
        this.addSubCommand(new DebugCommands.DebugNearSubCommand());
        this.addSubCommand(new DebugCommands.VillageSubCommand());
        this.addSubCommand(new SocialTestCommands.SetMoodSubCommand());
        this.addSubCommand(new SocialTestCommands.ThoughtSubCommand());
        this.addSubCommand(new DiagnosticsCommands.SearchSubCommand());
        this.addSubCommand(new DiagnosticsCommands.ToggleAiSubCommand());
        this.addSubCommand(new DiagnosticsCommands.AiStatusSubCommand());
        this.addSubCommand(new DiagnosticsCommands.ProximitySubCommand());
        this.addSubCommand(new DiagnosticsCommands.HouseCheckSubCommand());
        this.addSubCommand(new DiagnosticsCommands.ChestCheckSubCommand());
        this.addSubCommand(new DiagnosticsCommands.ChestShareSubCommand());
        this.addSubCommand(new DiagnosticsCommands.VillageStockSubCommand());
        this.addSubCommand(new DiagnosticsCommands.ChairCheckSubCommand());
        this.addSubCommand(new DespawnNearestSubCommand());
        this.addSubCommand(new RespawnMissingSubCommand());
        this.addSubCommand(new ForceEatSubCommand());
        this.addSubCommand(new ForceWorkSubCommand());
        this.addSubCommand(new FollowSubCommand());
        this.addSubCommand(new ForceKillSubCommand());
        this.addSubCommand(new SetProfessionSubCommand());
        this.addSubCommand(new ForcePlantSubCommand());
        this.addSubCommand(new SetGenderSubCommand());
        this.addSubCommand(new DiagnosticsCommands.CamDebugSubCommand());
        this.addSubCommand(new DiagnosticsCommands.UnstickSubCommand());
        this.addSubCommand(new DiagnosticsCommands.RescanSubCommand());
        this.addSubCommand(new LifecycleCommands.GrowBabySubCommand());
        this.addSubCommand(new LifecycleCommands.ForcePlaceBabySubCommand());
        this.addSubCommand(new ForceConstructSubCommand());
        this.addSubCommand(new DiagnosticsCommands.NpcStateSubCommand());
        this.addSubCommand(new LifecycleCommands.ForceBabySwapSubCommand());
        this.addSubCommand(new SocialTestCommands.ForceSocialSubCommand());
        this.addSubCommand(new SocialTestCommands.ForcePlaySubCommand());
        this.addSubCommand(new SocialTestCommands.TestFlirtSubCommand());
        this.addSubCommand(new SocialTestCommands.TestShoveSubCommand());
        this.addSubCommand(new SocialTestCommands.TestGreetSubCommand());
        this.addSubCommand(new SocialTestCommands.TestKissSubCommand());
        this.addSubCommand(new SocialTestCommands.TestProposeSubCommand());
        this.addSubCommand(new CostumeSubCommand());
        this.addSubCommand(new CarSubCommand());
        this.addSubCommand(new CarExitSubCommand());
        this.addSubCommand(new CarRemoveSubCommand());
        this.addSubCommand(new CarScaleSubCommand());
        this.addSubCommand(new CarSpeedSubCommand());
        this.addSubCommand(new CarSeatSubCommand());
        this.addSubCommand(new CatSubCommand());
        this.addSubCommand(new MerchantCommand());
        this.addSubCommand(new GiveAllItemsSubCommand());
        this.addSubCommand(new UiTestCommand());
    }

    @Override
    protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
            @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
        // If no subcommand is specified, show usage
        sendUsage(ctx);
    }

    private static void sendUsage(CommandContext ctx) {
        ctx.sendMessage(Message.raw("Usage: /simtale <spawn|interact|debug|tpall|clearall|clearmerchants|forcespawn|forcesleep|forcesocial|forceplay|testflirt|testshove|testgreet|forcepreg|forcebirth|setstage|marry|debugbeds|pregnancy|debugnear|setmood|search|toggleai|housecheck|chestcheck|chaircheck|despawnnearest|respawnmissing|forceeat|forcework|forceplant|setgender|camdebug|unstick|npcstate|forcebabyswap|forcekill|aistatus|setprofession|rescan|growbaby|forceplacebaby|forceconstruct|graveyard|putdown|costume|car|cat|items>"));
    }

    // --- SUBCOMMANDS ---

    private static final class GiveAllItemsSubCommand extends AbstractPlayerCommand {
        private static final List<String> MOD_ITEM_IDS = List.of(
                "Baby",
                "BirthdayCake",
                "Blueprint_TavernHouse",
                "Green_Block_Preview",
                "HouseBlueprint",
                "ImmigrationContract",
                "InnkeepersLedger",
                "InspectorsJournal",
                "PregnancyTest",
                "QuartermastersGlass",
                "Red_Block_Preview",
                "SimTale_Bathtub",
                "SimTale_Calhambeque",
                "SimTale_Coin",
                "SimTale_Coin_Gold",
                "SimTale_Coin_Thorium",
                "SimTaleGuide",
                "SimTale_PiggyBank",
                "SimTale_WhiteCat",
                "TownBell",
                "WeddingRing"
        );

        private GiveAllItemsSubCommand() {
            super("items", "Gives you one of every SimTale item");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            CombinedItemContainer inventory = InventoryComponent.getCombined(
                    store, ref, InventoryComponent.HOTBAR_FIRST);
            if (inventory == null) {
                ctx.sendMessage(Message.raw("[SimTale] Não consegui acessar seu inventário."));
                return;
            }

            List<ItemStack> items = new ArrayList<>(MOD_ITEM_IDS.size());
            for (String itemId : MOD_ITEM_IDS) {
                items.add(new ItemStack(itemId, 1));
            }

            if (!inventory.canAddItemStacks(items)) {
                ctx.sendMessage(Message.raw("[SimTale] Libere espaço no inventário para receber "
                        + items.size() + " itens."));
                return;
            }

            inventory.addItemStacks(items);
            ctx.sendMessage(Message.raw("[SimTale] Você recebeu os " + items.size()
                    + " itens do mod."));
        }
    }

    /**
     * PROTOTYPE (13/09, with automatic trigger added later in the same session): seasonal event
     * costume (Christmas/Halloween), manual, on the nearest NPC. See
     * {@link SeasonalCostumeHelper} for the automatic calendar trigger and shared apply/remove
     * code -- this command just finds the nearest NPC and delegates.
     * <p>
     * Uses the same mechanism that the Reaper already uses to swap models in real-time
     * (SimNPCFactory.applyModel -> ModelAsset -> Model.createScaledModel -> ModelComponent), but
     * pointing to a ModelAsset generated by scripts/generate_costume_assets.py
     * (src/main/resources/Server/Models/Events/Generated/*.json) whose "Parent" is the SPECIFIC
     * model id of that NPC (not the generic base model -- this is what keeps the NPC's own face
     * while in costume, see wiki/dev/experiments.md) and whose only extra DefaultAttachment is a
     * cosmetic item that the game itself uses for this
     * (Cosmetics/Head/SantaHat.blockymodel for Christmas -- literally the same model/texture/
     * GradientSet/GradientId combination from Server/Models/Christmas/Trork_Christmas.json
     * shipped by the game --, StrawHat.blockymodel with witch texture for Halloween).
     * <p>
     * None of this has been confirmed running in a live match yet -- see testing_checklist.md.
     */
    private static class CostumeSubCommand extends AbstractPlayerCommand {
        private final RequiredArg<String> eventArg;

        public CostumeSubCommand() {
            super("costume", "Tests a seasonal event costume (christmas|halloween|off|auto) on the nearest NPC");
            this.eventArg = this.withRequiredArg("event", "christmas|halloween|off|auto", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            String evento = ctx.get(this.eventArg).toLowerCase();

            if (evento.equals("auto")) {
                SimTaleConfig cfg = SimTaleConfigManager.getConfig();
                cfg.seasonalCostumesEnabled = !cfg.seasonalCostumesEnabled;
                SimTaleConfigManager.save();
                ctx.sendMessage(Message.raw("[SimTale] Fantasias sazonais automaticas: "
                        + (cfg.seasonalCostumesEnabled ? "ATIVADAS" : "DESATIVADAS")));
                return;
            }

            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            SimNPCComponent nearestNPC = null;
            double minDistance = Double.MAX_VALUE;
            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef == null || !npc.entityRef.isValid() || npc.isReaper) continue;
                TransformComponent npcTransform = npc.entityRef.getStore().getComponent(npc.entityRef, TransformComponent.getComponentType());
                if (playerTransform == null || npcTransform == null) continue;
                double distSq = playerTransform.getPosition().distanceSquared(npcTransform.getPosition());
                if (distSq < minDistance) {
                    minDistance = distSq;
                    nearestNPC = npc;
                }
            }
            if (nearestNPC == null) {
                ctx.sendMessage(Message.raw("No NPCs nearby."));
                return;
            }

            Ref<EntityStore> npcRef = nearestNPC.entityRef;
            PersistentModel pm = store.getComponent(npcRef, PersistentModel.getComponentType());
            if (pm == null) {
                ctx.sendMessage(Message.raw("[SimTale] NPC has no PersistentModel; could not change costume."));
                return;
            }
            if (evento.equals("off")) {
                boolean ok = SeasonalCostumeHelper.removeCostume(store, npcRef, nearestNPC);
                ctx.sendMessage(Message.raw(ok
                        ? "[SimTale] Costume removed from " + nearestNPC.name + "."
                        : "[SimTale] " + nearestNPC.name + " does not have an event costume equipped (or original model was not found)."));
                return;
            }

            String suffix;
            if (evento.equals("christmas") || evento.equals("natal")) {
                suffix = "Christmas";
            } else if (evento.equals("halloween")) {
                suffix = "Halloween";
            } else {
                ctx.sendMessage(Message.raw("[SimTale] Unknown event. Use: christmas, halloween, or off."));
                return;
            }

            /* The costume asset sets "Parent" to the SPECIFIC model id of this NPC (not to a
            generic base), generated by scripts/generate_costume_assets.py in
            Server/Models/Events/Generated/<currentId>_<event>.json -- this way the NPC keeps her
            own face (unique hair/face/clothing) instead of becoming visually identical to any
            other costumed NPC. See wiki/dev/experiments.md, section "the limitation of 'swapping the
            entire model'" (13/09). Same apply/revert logic used by the automatic calendar trigger
            in SeasonalCostumeHelper, so the two never drift out of sync regarding what the NPC is
            actually wearing.
            */
            boolean ok = SeasonalCostumeHelper.applyCostume(store, npcRef, nearestNPC, suffix);
            if (ok) {
                SeasonalCostumeHelper.MANUAL_COSTUMES.add(nearestNPC.entityId);
            }
            ctx.sendMessage(Message.raw(ok
                    ? "[SimTale] " + nearestNPC.name + " dressed for event '" + evento + "'. Use '/simtale costume off' to undo."
                    : "[SimTale] Failed -- asset not found for this NPC/event. Run scripts/generate_costume_assets.py."));
        }
    }

    private static class CarSubCommand extends AbstractPlayerCommand {
        public CarSubCommand() {
            super("car", "Spawns a drivable 1930s Calhambeque car at your position");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            if (transform == null) return;
            Vector3d pos = new Vector3d(transform.getPosition().x, transform.getPosition().y, transform.getPosition().z);
            float yaw = transform.getRotation().yaw();
            Ref<EntityStore> car = CalhambequeManager.spawnCalhambeque(store, pos, yaw);
            if (car != null) {
                ctx.sendMessage(Message.raw("[SimTale] Calhambeque Vintage dos Anos 1930 invocado com sucesso!"));
            } else {
                ctx.sendMessage(Message.raw("[SimTale] Falha ao invocar o Calhambeque."));
            }
        }
    }

    /** Way out of the car that works whatever the client does with jump/crouch. */
    private static class CarExitSubCommand extends AbstractPlayerCommand {
        public CarExitSubCommand() {
            super("carexit", "Gets you out of the Calhambeque");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            if (!CalhambequeManager.exitCar(store, ref, playerRef)) {
                ctx.sendMessage(Message.raw("[Calhambeque] Você não está em nenhum carro."));
            }
        }
    }

    private static class CarRemoveSubCommand extends AbstractPlayerCommand {
        public CarRemoveSubCommand() {
            super("carremove", "Puts the nearest empty Calhambeque back in your inventory");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent t = store.getComponent(ref, TransformComponent.getComponentType());
            Ref<EntityStore> carRef = t != null ? CalhambequeManager.nearestCar(store, t.getPosition(), 12.0) : null;
            CalhambequeComponent car = carRef != null ? store.getComponent(carRef, SimTale.CALHAMBEQUE_COMPONENT_TYPE) : null;
            if (car == null) {
                ctx.sendMessage(Message.raw("[Calhambeque] Nenhum carro a menos de 12 blocos."));
                return;
            }
            CalhambequeManager.pickUp(store, carRef, car, ref, playerRef);
        }
    }

    /* Tuning commands for the car's size and seat, applied live to every car and rider.
    Whole numbers only: the Hytale argument parser rejects a decimal point (see setmood). They are
    not saved; once the values look right they go into CalhambequeGeometry's defaults. */

    private static class CarScaleSubCommand extends AbstractPlayerCommand {
        private final RequiredArg<String> percentArg;

        public CarScaleSubCommand() {
            super("carscale", "Resizes every Calhambeque, in percent (220 = default)");
            this.percentArg = this.withRequiredArg("percent", "100 a 1000 (padrão 220)", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            int percent;
            try {
                percent = Integer.parseInt(ctx.get(this.percentArg).trim());
            } catch (NumberFormatException e) {
                ctx.sendMessage(Message.raw("[Calhambeque] Use um número inteiro, ex.: /simtale carscale 350"));
                return;
            }
            CalhambequeGeometry.setScale(percent / 100f);
            ctx.sendMessage(Message.raw("[Calhambeque] Tamanho: " + Math.round(CalhambequeGeometry.scale() * 100)
                    + "% (padrão " + Math.round(CalhambequeGeometry.DEFAULT_SCALE * 100) + "%)."));
        }
    }

    private static class CarSpeedSubCommand extends AbstractPlayerCommand {
        private final RequiredArg<String> percentArg;

        public CarSpeedSubCommand() {
            super("carspeed", "Changes every Calhambeque's top speed and acceleration, in percent (100 = default)");
            this.percentArg = this.withRequiredArg("percent", "25 a 400 (padrão 100)", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            int percent;
            try {
                percent = Integer.parseInt(ctx.get(this.percentArg).trim());
            } catch (NumberFormatException e) {
                ctx.sendMessage(Message.raw("[Calhambeque] Use um número inteiro, ex.: /simtale carspeed 150"));
                return;
            }
            CalhambequeGeometry.setSpeedPercent(percent);
            ctx.sendMessage(Message.raw("[Calhambeque] Velocidade: " + CalhambequeGeometry.speedPercent()
                    + "% (padrão " + CalhambequeGeometry.DEFAULT_SPEED_PERCENT + "%)."));
        }
    }

    private static class CarSeatSubCommand extends AbstractPlayerCommand {
        private final RequiredArg<String> sideArg;
        private final RequiredArg<String> heightArg;
        private final RequiredArg<String> backArg;

        public CarSeatSubCommand() {
            super("carseat", "Moves the Calhambeque seats (model units, 64 = 1 block at 1x)");
            this.sideArg = this.withRequiredArg("side", "do centro até o lado do volante (padrão 7)", ArgTypes.STRING);
            this.heightArg = this.withRequiredArg("height", "altura do assento (padrão 20)", ArgTypes.STRING);
            this.backArg = this.withRequiredArg("back", "para trás do centro (padrão 15)", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            int side, height, back;
            try {
                side = Integer.parseInt(ctx.get(this.sideArg).trim());
                height = Integer.parseInt(ctx.get(this.heightArg).trim());
                back = Integer.parseInt(ctx.get(this.backArg).trim());
            } catch (NumberFormatException e) {
                ctx.sendMessage(Message.raw("[Calhambeque] Use três números inteiros, ex.: /simtale carseat 7 20 15"));
                return;
            }
            CalhambequeGeometry.setSeat(side, height, back);
            ctx.sendMessage(Message.raw("[Calhambeque] Assento: lado " + side + ", altura " + height
                    + ", trás " + back + " (padrão " + CalhambequeGeometry.DEFAULT_SEAT_SIDE + " "
                    + CalhambequeGeometry.DEFAULT_SEAT_HEIGHT + " " + CalhambequeGeometry.DEFAULT_SEAT_BACK + ")."));
        }
    }

    private static class CatSubCommand extends AbstractPlayerCommand {
        public CatSubCommand() {
            super("cat", "Spawns a friendly White Cat at your position");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            if (transform == null) return;
            Vector3d pos = new Vector3d(transform.getPosition().x, transform.getPosition().y, transform.getPosition().z);
            float yaw = transform.getRotation().yaw();
            Ref<EntityStore> cat = WhiteCatManager.spawnWhiteCat(store, pos, yaw);
            if (cat != null) {
                ctx.sendMessage(Message.raw("[SimTale] Gatinho Branco invocado com sucesso!"));
            } else {
                ctx.sendMessage(Message.raw("[SimTale] Falha ao invocar o gatinho branco."));
            }
        }
    }


    private static class SpawnSubCommand extends AbstractPlayerCommand {
        private final RequiredArg<String> npcTypeArg;

        public SpawnSubCommand() {
            super("spawn", "Spawns a SimTale NPC");
            this.npcTypeArg = this.withRequiredArg("type", "SLOTHIAN|TRORK|HUMAN_MALE|HUMAN_FEMALE|CHILD_MALE|CHILD_FEMALE", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            String typeName = ctx.get(this.npcTypeArg);
            SimNPCFactory.NPCType type;
            try {
                type = SimNPCFactory.NPCType.valueOf(typeName.toUpperCase());
            } catch (IllegalArgumentException e) {
                ctx.sendMessage(Message.translation("general.cmd.spawn.error").param("type", "SLOTHIAN/TRORK/HUMAN_MALE/HUMAN_FEMALE/CHILD_MALE/CHILD_FEMALE"));
                return;
            }
            /* The Reaper is ephemeral now — spawned automatically for a specific death and
            removed once the ritual finishes (RoutineAISystem's DYING->DEAD transition), not a
            standing NPC the player summons ahead of time.
            */
            if (type == SimNPCFactory.NPCType.REAPER) {
                ctx.sendMessage(Message.raw("[SimTale] The Reaper can no longer be summoned manually -- he appears automatically when an NPC dies."));
                return;
            }

            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            // `assert` is stripped at runtime without -ea, so these were not real checks.
            if (transform == null) {
                ctx.sendMessage(Message.raw("Could not get your position."));
                return;
            }
            /* Copied first: joml's add mutates in place, so offsetting the live transform vector
            teleports the player instead of picking a spot beside them.
            */
            Vector3d pos = new Vector3d(transform.getPosition()).add(2, 0, 2);

            Ref<EntityStore> npcRef = SimNPCFactory.spawnNPC(store, pos, type);
            SimNPCComponent comp = store.getComponent(npcRef, SimTale.SIM_NPC_COMPONENT_TYPE);

            // Save initial state to DB
            if (comp != null) {
                SimNPCPersistence.saveNPC(comp);
            }

            ctx.sendMessage(Message.translation("general.cmd.spawn.success").param("type", type.name()));
        }
    }

    private static class InteractSubCommand extends AbstractPlayerCommand {
        public InteractSubCommand() {
            super("interact", "Opens the interaction screen with the nearest NPC");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            // If no NPCs tracked (e.g., after world reload), try to reassemble from database
            if (SimTale.ACTIVE_NPCS.isEmpty()) {
                ctx.sendMessage(Message.translation("general.cmd.reload.db"));
                SimNPCPersistence.reassembleActiveNPCs(world);
            }
            
            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            SimNPCComponent nearestNPC = null;
            double minDistance = Double.MAX_VALUE;

            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef != null && npc.entityRef.isValid()) {
                    TransformComponent npcTransform = npc.entityRef.getStore().getComponent(npc.entityRef, TransformComponent.getComponentType());
                    if (playerTransform != null && npcTransform != null) {
                        Vector3d pPos = playerTransform.getPosition();
                        Vector3d nPos = npcTransform.getPosition();
                        double distSq = pPos.distanceSquared(nPos);
                        if (distSq < minDistance) {
                            minDistance = distSq;
                            nearestNPC = npc;
                        }
                    }
                }
            }

            if (nearestNPC == null) {
                ctx.sendMessage(Message.translation("general.cmd.interact.none"));
                return;
            }

            Player player = store.getComponent(ref, Player.getComponentType());
            if (player == null) {
                ctx.sendMessage(Message.raw("Player component unavailable."));
                return;
            }
            if (!MerchantInteractionHelper.openIfMerchant(player, playerRef, ref, nearestNPC, store)) {
                player.getPageManager().openCustomPage(ref, store, new NPCInteractionPage(playerRef, player, nearestNPC));
            }
            ctx.sendMessage(Message.translation("general.cmd.interact.success").param("name", nearestNPC.name));
        }
    }

    private static class TpAllSubCommand extends AbstractPlayerCommand {
        public TpAllSubCommand() {
            super("tpall", "Teleports all active NPCs to your position");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            if (playerTransform == null) return;
            Vector3d pPos = playerTransform.getPosition();
            int count = 0;
            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef != null && npc.entityRef.isValid()) {
                    TransformComponent npcTransform = npc.entityRef.getStore().getComponent(npc.entityRef, TransformComponent.getComponentType());
                    if (npcTransform != null) {
                        npcTransform.setPosition(new Vector3d(pPos.x + (Math.random() - 0.5) * 4, pPos.y, pPos.z + (Math.random() - 0.5) * 4));
                        npc.entityRef.getStore().putComponent(npc.entityRef, TransformComponent.getComponentType(), npcTransform);
                        count++;
                    }
                }
            }
            ctx.sendMessage(Message.raw("Teleported " + count + " SimTale NPCs to your position."));
        }
    }

    private static class ClearAllSubCommand extends AbstractPlayerCommand {
        public ClearAllSubCommand() {
            super("clearall", "Removes all SimTale NPCs from the world and database");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            int count = 0;
            List<SimNPCComponent> toRemove = new ArrayList<>(SimTale.ACTIVE_NPCS);
            for (SimNPCComponent npc : toRemove) {
                PlumbobSystem.removePlumbob(npc.entityId);
                com.cookieukw.SimTale.systems.EmoteBubbleSystem.removeThought(npc.entityId);

                /* Untrack and archive before removing the entity. EntityRemoveEvent fires
                synchronously, and the new external-removal warning would otherwise treat this
                deliberate command as a bug for every resident in the village.
                */
                SimTale.untrackNpc(npc);
                SimNPCPersistence.archiveToGraveyard(npc.entityId);

                if (npc.entityRef != null && npc.entityRef.isValid()) {
                    store.removeEntity(npc.entityRef, RemoveReason.REMOVE);
                    count++;
                }
            }
            SimTale.clearActiveNpcs();

            /* Sweep the database as well. Removing the entities is not enough: records for NPCs
            that are not currently tracked (unloaded chunks, entities already gone, leftovers
            from earlier sessions) would otherwise survive and be resurrected. The old cleanup
            path used Caskara's static delete helper, which targeted "default" instead of "simtale".

            Archived first, one by one, so the untracked ones reach the graveyard too instead of
            being the only NPCs the command can still destroy for good.
            */
            for (SimNPCData data : SimNPCPersistence.listAll()) {
                if (data.id == null) continue;
                try {
                    SimNPCPersistence.archiveToGraveyard(UUID.fromString(data.id));
                } catch (IllegalArgumentException ignored) {
                    // Malformed id: nothing to archive, deleteAll below still clears it.
                }
            }
            int purged = SimNPCPersistence.deleteAll();
            int visitsPurged = MerchantVisitPersistence.deleteAll(world);

            ctx.sendMessage(Message.raw("Removed " + count + " NPCs from the world and "
                    + purged + " bank records; cleared " + visitsPurged + " saved merchant visit(s)."));
        }
    }

    /** Clears only temporary travelling merchants and their visit records, leaving residents intact. */
    private static class ClearMerchantsSubCommand extends AbstractPlayerCommand {
        ClearMerchantsSubCommand() {
            super("clearmerchants", "Removes temporary travelling merchants and clears their saved visits");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            int removedEntities = 0;
            for (SimNPCComponent npc : new ArrayList<>(SimTale.ACTIVE_NPCS)) {
                if (npc.entityId == null || npc.entityRef == null || !npc.entityRef.isValid()) continue;
                var visit = store.getComponent(npc.entityRef, SimTale.MERCHANT_VISITOR_COMPONENT_TYPE);
                if (visit == null) continue;

                SimTale.untrackNpc(npc);
                PlumbobSystem.removePlumbob(npc.entityId);
                com.cookieukw.SimTale.systems.EmoteBubbleSystem.removeThought(npc.entityId);
                SimNPCPersistence.deleteNPC(npc.entityId);
                store.removeEntity(npc.entityRef, RemoveReason.REMOVE);
                removedEntities++;
            }

            // Remove orphaned permanent-roster rows left by older versions as well as the visit rows.
            for (MerchantVisitData visit : MerchantVisitPersistence.list(world)) {
                if (visit == null) continue;
                String id = visit.visitId != null && !visit.visitId.isBlank()
                        ? visit.visitId : visit.merchantName;
                try {
                    if (id != null) SimNPCPersistence.deleteNPC(UUID.fromString(id));
                } catch (IllegalArgumentException ignored) {
                    // A legacy non-UUID visit key has no matching SimNPCData id.
                }
            }
            int removedVisits = MerchantVisitPersistence.deleteAll(world);
            SimTaleMarkerProvider.requestRefresh();
            ctx.sendMessage(Message.raw("Removed " + removedEntities + " active merchant(s) and "
                    + removedVisits + " saved merchant visit(s). Other NPCs were left untouched."));
        }
    }

    /**
     * Recovers a saved resident whose entity is no longer in the world (lost spawn marker,
     * external mod removal, an old crash). Revival mints a new entity UUID and remaps every
     * stored reference, exactly like the graveyard revive path.
     *
     * <p>Without an argument the command only lists candidates; respawning is deliberate because
     * an NPC whose chunk is merely unloaded can also look "missing" to the entity index.
     */
    private static class RespawnMissingSubCommand extends AbstractPlayerCommand {
        private final OptionalArg<String> nameArg;

        public RespawnMissingSubCommand() {
            super("respawnmissing", "Recreates a saved NPC whose entity disappeared from the world");
            this.nameArg = this.withOptionalArg("name", "Name (or part of the name) of the missing NPC", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            if (transform == null) {
                ctx.sendMessage(Message.raw("[SimTale] Could not read your position."));
                return;
            }

            List<SimNPCData> missing = new ArrayList<>();
            for (SimNPCData data : SimNPCPersistence.listAll()) {
                if (data == null || data.id == null) continue;

                UUID id;
                try {
                    id = UUID.fromString(data.id);
                } catch (IllegalArgumentException ignored) {
                    continue;
                }

                Ref<EntityStore> existing = world.getEntityStore().getRefFromUUID(id);
                SimNPCComponent tracked = SimTale.findNpc(id);
                boolean alive = existing != null
                        || (tracked != null && tracked.entityRef != null && tracked.entityRef.isValid());
                if (!alive) missing.add(data);
            }

            if (missing.isEmpty()) {
                ctx.sendMessage(Message.raw("[SimTale] No missing NPCs: every saved resident has a live entity."));
                return;
            }

            String query = ctx.get(this.nameArg);
            if (query == null || query.isBlank()) {
                StringBuilder names = new StringBuilder();
                int shown = 0;
                for (SimNPCData data : missing) {
                    if (shown++ >= 15) {
                        names.append(", ...");
                        break;
                    }
                    if (shown > 1) names.append(", ");
                    names.append(data.name);
                }
                ctx.sendMessage(Message.raw("[SimTale] Missing NPCs (" + missing.size() + "): " + names));
                ctx.sendMessage(Message.raw("[SimTale] Use /simtale respawnmissing <name> to bring one back."));
                ctx.sendMessage(Message.raw("[SimTale] Only do this for true disappearances; an NPC in an unloaded chunk can also look missing."));
                return;
            }

            String needle = query.toLowerCase(java.util.Locale.ROOT);
            List<SimNPCData> matches = new ArrayList<>();
            for (SimNPCData data : missing) {
                if (data.name != null && data.name.toLowerCase(java.util.Locale.ROOT).contains(needle)) {
                    matches.add(data);
                }
            }

            if (matches.isEmpty()) {
                ctx.sendMessage(Message.raw("[SimTale] No missing NPC matches '" + query + "'."));
                return;
            }
            if (matches.size() > 1) {
                StringBuilder names = new StringBuilder();
                for (SimNPCData data : matches) {
                    if (names.length() > 0) names.append(", ");
                    names.append(data.name);
                }
                ctx.sendMessage(Message.raw("[SimTale] More than one missing NPC matches: " + names));
                return;
            }

            SimNPCData data = matches.get(0);
            UUID oldId;
            try {
                oldId = UUID.fromString(data.id);
            } catch (IllegalArgumentException e) {
                ctx.sendMessage(Message.raw("[SimTale] That NPC has a malformed id."));
                return;
            }

            Vector3d spawnAt = new Vector3d(transform.getPosition()).add(1.0, 0.0, 1.0);
            String name = data.name;

            /* Untrack the stale component before the deferred revival creates a new UUID. */
            SimNPCComponent stale = SimTale.findNpc(oldId);
            if (stale != null) {
                SimTale.untrackNpc(stale);
            }
            PlumbobSystem.removePlumbob(oldId);
            com.cookieukw.SimTale.systems.EmoteBubbleSystem.removeThought(oldId);

            ctx.sendMessage(Message.raw("[SimTale] Respawning '" + name + "' near you..."));

            world.execute(() -> {
                Store<EntityStore> liveStore = world.getEntityStore().getStore();
                SimNPCPersistence.archiveToGraveyard(oldId);
                SimNPCRevival.Result result = SimNPCRevival.revive(liveStore, world, spawnAt, oldId);
                if (!result.ok()) {
                    playerRef.sendMessage(Message.raw("[SimTale] Could not respawn '" + name
                            + "': " + result.failure() + ". The record remains in the graveyard."));
                    return;
                }
                playerRef.sendMessage(Message.raw("[SimTale] '" + result.npc().name
                        + "' is back in the world" + (result.reclaimedBed() ? " with her old bed." : ".")));
            });
        }
    }

    private static class ForceSpawnSubCommand extends AbstractPlayerCommand {
        private final OptionalArg<String> npcTypeArg;

        public ForceSpawnSubCommand() {
            super("forcespawn", "Forces the immediate spawn of an NPC for debugging");
            this.npcTypeArg = this.withOptionalArg("type", "SLOTHIAN|TRORK|HUMAN_MALE|HUMAN_FEMALE|CHILD_MALE|CHILD_FEMALE", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            String typeName = ctx.get(this.npcTypeArg);
            SimNPCFactory.NPCType type;
            if (typeName != null) {
                try {
                    type = SimNPCFactory.NPCType.valueOf(typeName.toUpperCase());
                } catch (IllegalArgumentException e) {
                    ctx.sendMessage(Message.translation("general.cmd.spawn.error").param("type", "SLOTHIAN/TRORK/HUMAN_MALE/HUMAN_FEMALE/CHILD_MALE/CHILD_FEMALE"));
                    return;
                }
            } else {
                type = Math.random() > 0.5 ? SimNPCFactory.NPCType.HUMAN_MALE : SimNPCFactory.NPCType.HUMAN_FEMALE;
            }

            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            if (transform == null) {
                ctx.sendMessage(Message.raw("Could not get your position."));
                return;
            }
            /* Copied first: joml's add mutates in place, so offsetting the live transform vector
            teleports the player instead of picking a spot beside them.
            */
            Vector3d pos = new Vector3d(transform.getPosition()).add(2, 0, 2);

            Ref<EntityStore> npcRef = SimNPCFactory.spawnNPC(store, pos, type);
            SimNPCComponent comp = store.getComponent(npcRef, SimTale.SIM_NPC_COMPONENT_TYPE);

            if (comp != null) {
                SimNPCPersistence.saveNPC(comp);
            }

            ctx.sendMessage(Message.raw("Forced spawn of debug NPC of type: " + type.name()));
        }
    }

    private static class ForceSleepSubCommand extends AbstractPlayerCommand {
        public ForceSleepSubCommand() {
            super("forcesleep", "Forces the nearest NPC to find a bed and sleep");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            SimNPCComponent nearestNPC = null;
            double minDistance = Double.MAX_VALUE;

            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef != null && npc.entityRef.isValid()) {
                    TransformComponent npcTransform = npc.entityRef.getStore().getComponent(npc.entityRef, TransformComponent.getComponentType());
                    if (playerTransform != null && npcTransform != null) {
                        Vector3d pPos = playerTransform.getPosition();
                        Vector3d nPos = npcTransform.getPosition();
                        double distSq = pPos.distanceSquared(nPos);
                        if (distSq < minDistance) {
                            minDistance = distSq;
                            nearestNPC = npc;
                        }
                    }
                }
            }

            if (nearestNPC == null) {
                ctx.sendMessage(Message.raw("No NPCs nearby."));
                return;
            }

            NeedsHelper.setNeed(null, nearestNPC.entityRef, NeedsHelper.ENERGY_ID, 0f);
            nearestNPC.forceSleep = true;
            
            ctx.sendMessage(Message.raw("Forcing " + nearestNPC.name + " to go sleep! Energy set to 0."));
        }
    }

    /**
     * Debug-only: starts building a TavernHouse at the player's position immediately, skipping
     * the Blueprint_TavernHouse item's right-click preview/confirm flow entirely — same
     * reasoning as {@code ForcePlaceBabySubCommand} above (the click pipeline this depends on,
     * {@code SimTaleEventHandler}, was unreliable to test against). Goes straight to
     * {@code ConstructionPreviewManager.commit}, which does not check {@code isClear} itself
     * (only the click-handler's caller did) — so unlike the normal flow, this does not refuse an
     * obstructed site. That is intentional for a debug command; the normal blueprint flow still
     * enforces it.
     */
    private static class ForceConstructSubCommand extends AbstractPlayerCommand {
        public ForceConstructSubCommand() {
            super("forceconstruct", "Starts building a TavernHouse at your position, bypassing the blueprint item's click flow");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent transform = store.getComponent(ref, TransformComponent.getComponentType());
            if (transform == null) {
                ctx.sendMessage(Message.raw("[SimTale] Could not get your position."));
                return;
            }
            Vector3d pos = transform.getPosition();
            Vector3i anchor = new Vector3i((int) pos.x, (int) pos.y, (int) pos.z);

            ConstructionPreviewManager.start(playerRef.getUuid(), "TavernHouse", anchor);
            ConstructionSiteComponent committed = ConstructionPreviewManager.commit(playerRef.getUuid(), world);
            if (committed != null) {
                committed.facing = Rotation4.NORTH;
                committed.roofFacing = Rotation4.NORTH;
                committed.isBuilding = true;
                ctx.sendMessage(Message.raw("[SimTale] TavernHouse construction started at your position."));
            } else {
                ctx.sendMessage(Message.raw("[SimTale] Failed to start construction."));
            }
        }
    }

    // debugbeds, forget, debugchests and debugnear now live in DebugCommands.

    /**
     * Removes the nearest tracked NPC outright: no death flow, no Reaper, no grief for the
     * family — just gone, as if she had never been tracked at all.
     *
     * <p>Exists specifically to clean up after the duplicate-body bug documented on
     * {@code GrowthManager.onStageChanged}'s TODDLER branch (testing_checklist.md, 12/09): a
     * child whose BABY->TODDLER transition re-ran left 2-3 fully live, independently-ticking
     * bodies sharing one name in the world, all still tracked in {@code ACTIVE_NPCS}. {@code
     * forcekill} is the wrong tool for that — it is a real in-fiction death, complete with a
     * Reaper spawning to collect the soul, and would tell every relative of a *technical
     * duplicate* that she died. This command skips all of that: it removes the live entity, drops
     * it from {@code ACTIVE_NPCS}, and deletes its saved {@code SimNPCData} record, so a stray
     * copy can be erased without leaving a death behind that never actually happened in the
     * story.
     *
     * <p>Deliberately does not touch {@code GrowthComponent}/{@code ACTIVE_CHILDREN} or the
     * family bond records — those already collapsed back down to one entry on their own (every
     * re-run of the buggy branch rewrote the same {@code GrowthComponent} object and the same
     * Caskara key), so the only actual duplication to clean up is the extra live bodies.
     */
    private static class DespawnNearestSubCommand extends AbstractPlayerCommand {
        public DespawnNearestSubCommand() {
            super("despawnnearest", "Removes the nearest NPC with no death flow (cleanup for duplicate-body bugs)");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            if (playerTransform == null) {
                ctx.sendMessage(Message.raw("No player transform."));
                return;
            }

            SimNPCComponent nearestNPC = null;
            double minDistance = Double.MAX_VALUE;
            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef == null || !npc.entityRef.isValid() || npc.isReaper) continue;
                TransformComponent npcTransform =
                        npc.entityRef.getStore().getComponent(npc.entityRef, TransformComponent.getComponentType());
                if (npcTransform == null) continue;
                double distSq = playerTransform.getPosition().distanceSquared(npcTransform.getPosition());
                if (distSq < minDistance) {
                    minDistance = distSq;
                    nearestNPC = npc;
                }
            }

            if (nearestNPC == null) {
                ctx.sendMessage(Message.raw("No NPCs nearby."));
                return;
            }

            String name = nearestNPC.name;
            UUID entityId = nearestNPC.entityId;
            Ref<EntityStore> npcRef = nearestNPC.entityRef;

            SimTale.untrackNpc(nearestNPC);
            if (entityId != null) {
                try {
                    SimNPCPersistence.deleteNPC(entityId);
                } catch (Exception e) {
                    HytaleLogger.forEnclosingClass().atWarning()
                            .log("SimTale: falha ao apagar registro de '" + name + "': " + e);
                }
            }
            if (npcRef.isValid()) {
                store.removeEntity(npcRef, RemoveReason.REMOVE);
            }

            ctx.sendMessage(Message.raw("[SimTale] '" + name + "' (id=" + entityId + ") removed without death flow."));
            HytaleLogger.forEnclosingClass().atInfo()
                    .log("SimTale: '" + name + "' (id=" + entityId + ") despawned via /simtale despawnnearest");
        }
    }

    private static class ForceEatSubCommand extends AbstractPlayerCommand {
        public ForceEatSubCommand() {
            super("forceeat", "Forces the nearest NPC to eat from a chest");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            SimNPCComponent nearestNPC = null;
            double minDistance = Double.MAX_VALUE;

            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef != null && npc.entityRef.isValid()) {
                    TransformComponent npcTransform = npc.entityRef.getStore().getComponent(npc.entityRef, TransformComponent.getComponentType());
                    if (playerTransform != null && npcTransform != null) {
                        Vector3d pPos = playerTransform.getPosition();
                        Vector3d nPos = npcTransform.getPosition();
                        double distSq = pPos.distanceSquared(nPos);
                        if (distSq < minDistance) {
                            minDistance = distSq;
                            nearestNPC = npc;
                        }
                    }
                }
            }

            if (nearestNPC == null) {
                ctx.sendMessage(Message.raw("No NPCs nearby."));
                return;
            }

            NeedsHelper.setNeed(null, nearestNPC.entityRef, NeedsHelper.HUNGER_ID, 0f);
            RoutineAIComponent ai = store.getComponent(nearestNPC.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
            if (ai != null) {
                ai.currentTask = RoutineAIComponent.TaskType.FINDING_FOOD;
                ai.targetBlockPosition = null;
                /* Backdate past the search cooldown so the chest search runs this tick instead
                of five seconds from now. The forced flag then survives for as long as the NPC is
                still in a feeding task (see RoutineAISystem), so bedtime cannot yank her out of
                the walk before she reaches the chest — which is exactly what happened when this
                command was used at night.
                */
                ai.taskStartTime = world.getTick() - NPCHungerHelper.FOOD_SEARCH_COOLDOWN_TICKS;
                ai.forcedByDebug = true;
                store.putComponent(nearestNPC.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE, ai);
            }
            
            ctx.sendMessage(Message.raw("Forcing " + nearestNPC.name + " to go eat! Hunger set to 0."));
        }
    }

    private static class ForceWorkSubCommand extends AbstractPlayerCommand {
        public ForceWorkSubCommand() {
            super("forcework", "Forces the nearest NPC to work (farm or hunt)");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            SimNPCComponent nearestNPC = null;
            double minDistance = Double.MAX_VALUE;

            /* NPCWorkHelper.handleWorkLogic only ever reacts to this trigger for Farmer/Hunter/
            Fisherman (systems/NPCWorkHelper.java:121) — every other profession picked here
            would set the debug flag on an NPC nothing ever reads it from, and silently do nothing.
            */
            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef != null && npc.entityRef.isValid()
                        && (npc.profession == Profession.FARMER
                            || npc.profession == Profession.HUNTER
                            || npc.profession == Profession.FISHERMAN
                            || npc.profession == Profession.LUMBERJACK
                            || npc.profession == Profession.MINER)) {
                    TransformComponent npcTransform = npc.entityRef.getStore().getComponent(npc.entityRef, TransformComponent.getComponentType());
                    if (playerTransform != null && npcTransform != null) {
                        Vector3d pPos = playerTransform.getPosition();
                        Vector3d nPos = npcTransform.getPosition();
                        double distSq = pPos.distanceSquared(nPos);
                        if (distSq < minDistance) {
                            minDistance = distSq;
                            nearestNPC = npc;
                        }
                    }
                }
            }

            if (nearestNPC == null) {
                ctx.sendMessage(Message.raw("No Farmer, Hunter, Fisherman or Lumberjack NPC nearby."));
                return;
            }

            RoutineAIComponent ai = store.getComponent(nearestNPC.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
            if (ai != null) {
                ai.currentTask = RoutineAIComponent.TaskType.IDLE;
                ai.forcedByDebug = true;
                ai.taskStartTime = world.getTick();
                store.putComponent(nearestNPC.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE, ai);
                /* The actual scan (deposit-if-carrying, then harvest-or-plant / hunt) runs on
                NPCWorkHelper's next tick, not synchronously here, so this can't promise it found
                something — only that the check will run immediately instead of on its normal
                100-tick stagger.
                */
                ctx.sendMessage(Message.raw(nearestNPC.name + " (" + nearestNPC.profession.name()
                    + ") will check for work on next tick -- will only have a visible effect if "
                    + "harvesting/planting/hunting/fishing/woodcutting is available nearby."));
            } else {
                ctx.sendMessage(Message.raw("NPC AI not active."));
            }
        }
    }

    /**
     * Makes the nearest NPC follow the player using the same leash/pathfinding every other
     * errand uses. {@code /simtale follow stop} releases every NPC currently following the
     * player, which is more predictable than trying to guess which one "nearest" means after
     * the player has walked away from it.
     */
    private static class FollowSubCommand extends AbstractPlayerCommand {
        private final OptionalArg<String> actionArg;

        public FollowSubCommand() {
            super("follow", "Makes the nearest NPC follow you. Use /simtale follow stop to stop.");
            this.actionArg = this.withOptionalArg("action", "stop|off|parar", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            String action = ctx.get(this.actionArg);

            if (action != null && !action.isBlank()
                    && (action.equalsIgnoreCase("stop")
                        || action.equalsIgnoreCase("off")
                        || action.equalsIgnoreCase("parar"))) {
                int stopped = 0;
                for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                    if (npc.entityRef == null || !npc.entityRef.isValid() || npc.isReaper) continue;
                    RoutineAIComponent ai = store.getComponent(npc.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
                    if (ai != null && playerRef.getUuid().equals(ai.followPlayerId)) {
                        RoutineAISystem.stopFollowing(npc.entityRef, ai);
                        stopped++;
                    }
                }
                ctx.sendMessage(Message.raw(stopped == 0
                        ? "No NPC is following you."
                        : "Stopped " + stopped + " NPC(s) from following you."));
                return;
            }

            if (action != null && !action.isBlank()
                    && !action.equalsIgnoreCase("start")
                    && !action.equalsIgnoreCase("on")
                    && !action.equalsIgnoreCase("seguir")) {
                ctx.sendMessage(Message.raw("Usage: /simtale follow [stop]"));
                return;
            }

            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            if (playerTransform == null) {
                ctx.sendMessage(Message.raw("Could not read your position."));
                return;
            }

            SimNPCComponent nearestNPC = null;
            double minDistance = Double.MAX_VALUE;
            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef == null || !npc.entityRef.isValid() || npc.isReaper) continue;
                if (WorldUtil.fromEntityRef(npc.entityRef) != world) continue;
                TransformComponent npcTransform = store.getComponent(npc.entityRef,
                        TransformComponent.getComponentType());
                if (npcTransform == null) continue;
                double distSq = playerTransform.getPosition().distanceSquared(npcTransform.getPosition());
                if (distSq < minDistance) {
                    minDistance = distSq;
                    nearestNPC = npc;
                }
            }

            if (nearestNPC == null) {
                ctx.sendMessage(Message.raw("No NPCs nearby."));
                return;
            }

            RoutineAIComponent ai = store.getComponent(nearestNPC.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
            if (ai == null) {
                ctx.sendMessage(Message.raw("NPC AI not active."));
                return;
            }

            if (ai.currentTask == RoutineAIComponent.TaskType.DYING
                    || ai.currentTask == RoutineAIComponent.TaskType.DEAD
                    || ai.currentTask == RoutineAIComponent.TaskType.REAPING) {
                ctx.sendMessage(Message.raw(nearestNPC.name + " is busy dying right now."));
                return;
            }

            if (playerRef.getUuid().equals(ai.followPlayerId)) {
                ctx.sendMessage(Message.raw(nearestNPC.name + " is already following you."));
                return;
            }

            if (!RoutineAISystem.startFollowing(nearestNPC.entityRef, nearestNPC, ai,
                    playerRef.getUuid(), store, world)) {
                ctx.sendMessage(Message.raw(nearestNPC.name + " cannot follow you right now."));
                return;
            }

            ctx.sendMessage(Message.raw(nearestNPC.name
                    + " is now following you. Use /simtale follow stop to stop."));
        }
    }

    /**
     * Debug-only: assigns a profession directly, bypassing chat (needs friendship &gt; 20, see
     * {@code SimTaleChatHandler.handleProfessionChange}) and the item-based UI assignment (needs
     * the right tool in hand and isn't guaranteed to land on the NPC you're aiming at). Useful
     * for testing a specific profession's work cycle without first winning the NPC over.
     */
    private static class SetProfessionSubCommand extends AbstractPlayerCommand {
        private final RequiredArg<String> profArg;

        public SetProfessionSubCommand() {
            super("setprofession", "Forces the nearest NPC's profession, no affinity or item needed");
            this.profArg = this.withRequiredArg("profession",
                    "UNEMPLOYED|MINER|FARMER|FISHERMAN|LUMBERJACK|GUARD|EXPLORER|BUILDER|HUNTER", ArgTypes.STRING);
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            String profName = ctx.get(this.profArg);
            Profession profession;
            try {
                profession = Profession.valueOf(profName.toUpperCase());
            } catch (IllegalArgumentException e) {
                ctx.sendMessage(Message.raw("Invalid profession. Choose from: UNEMPLOYED/MINER/FARMER/FISHERMAN/LUMBERJACK/GUARD/EXPLORER/BUILDER/HUNTER"));
                return;
            }

            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            SimNPCComponent nearestNPC = null;
            double minDistance = Double.MAX_VALUE;

            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef != null && npc.entityRef.isValid()) {
                    TransformComponent npcTransform = npc.entityRef.getStore().getComponent(npc.entityRef, TransformComponent.getComponentType());
                    if (playerTransform != null && npcTransform != null) {
                        double distSq = playerTransform.getPosition().distanceSquared(npcTransform.getPosition());
                        if (distSq < minDistance) {
                            minDistance = distSq;
                            nearestNPC = npc;
                        }
                    }
                }
            }

            if (nearestNPC == null) {
                ctx.sendMessage(Message.raw("No NPCs nearby."));
                return;
            }

            nearestNPC.profession = profession;
            ctx.sendMessage(Message.raw(nearestNPC.name + " is now a " + profession.name().toLowerCase() + "."));
        }
    }

    private static class ForceKillSubCommand extends AbstractPlayerCommand {
        public ForceKillSubCommand() {
            super("forcekill", "Forces the nearest NPC into the death flow (a Reaper spawns automatically to collect the soul)");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            SimNPCComponent nearestNPC = null;
            double minDistance = Double.MAX_VALUE;

            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef != null && npc.entityRef.isValid() && !npc.isReaper) {
                    TransformComponent npcTransform = npc.entityRef.getStore().getComponent(npc.entityRef, TransformComponent.getComponentType());
                    if (playerTransform != null && npcTransform != null) {
                        double distSq = playerTransform.getPosition().distanceSquared(npcTransform.getPosition());
                        if (distSq < minDistance) {
                            minDistance = distSq;
                            nearestNPC = npc;
                        }
                    }
                }
            }

            if (nearestNPC == null) {
                ctx.sendMessage(Message.raw("No NPCs nearby."));
                return;
            }

            RoutineAIComponent ai = store.getComponent(nearestNPC.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
            if (ai == null) {
                ctx.sendMessage(Message.raw("NPC AI not active."));
                return;
            }

            ai.currentTask = RoutineAIComponent.TaskType.DYING;
            ai.forcedByDebug = true;
            ai.taskStartTime = world.getTick();
            store.putComponent(nearestNPC.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE, ai);

            ctx.sendMessage(Message.raw("Forcing " + nearestNPC.name + " to die. In ~200 ticks a Reaper will appear automatically to collect the soul."));
        }
    }

    private static class ForcePlantSubCommand extends AbstractPlayerCommand {
        public ForcePlantSubCommand() {
            super("forceplant", "Forces the nearest Farmer NPC to plant in nearby plowed land");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            TransformComponent playerTransform = store.getComponent(ref, TransformComponent.getComponentType());
            SimNPCComponent nearestNPC = null;
            double minDistance = Double.MAX_VALUE;

            for (SimNPCComponent npc : SimTale.ACTIVE_NPCS) {
                if (npc.entityRef != null && npc.entityRef.isValid() && npc.profession == Profession.FARMER) {
                    TransformComponent npcTransform = npc.entityRef.getStore().getComponent(npc.entityRef, TransformComponent.getComponentType());
                    if (playerTransform != null && npcTransform != null) {
                        Vector3d pPos = playerTransform.getPosition();
                        Vector3d nPos = npcTransform.getPosition();
                        double distSq = pPos.distanceSquared(nPos);
                        if (distSq < minDistance) {
                            minDistance = distSq;
                            nearestNPC = npc;
                        }
                    }
                }
            }

            if (nearestNPC == null) {
                ctx.sendMessage(Message.translation("general.cmd.forceplant.not_farmer"));
                return;
            }

            /* Ensure they have seeds. Goes through NPCWorkHelper.getInventory rather than reading
            the Storage component directly — it self-heals NPCs still carrying the engine's
            default zero-capacity EmptyItemContainer (see NPCWorkHelper.getInventory).
            */
            ItemContainer inv = NPCWorkHelper.getInventory(store, nearestNPC.entityRef);
            if (inv != null) {
                String seed = NPCWorkHelper.findSeedInInventory(inv);
                if (seed == null) {
                    // Give them 5 carrot seeds to start
                    ItemStack seedStack = new ItemStack("Plant_Seeds_Carrot", 5);
                    if (inv.canAddItemStack(seedStack)) {
                        inv.addItemStack(seedStack);
                        SIM_LOGGER.debug("[SimTale] forceplant gave {} 5x Plant_Seeds_Carrot; findSeedInInventory now returns '{}'",
                                nearestNPC.name, NPCWorkHelper.findSeedInInventory(inv));
                        ctx.sendMessage(Message.translation("general.cmd.forceplant.seeds_added").param("name", nearestNPC.name));
                    } else {
                        StringBuilder contents = new StringBuilder();
                        for (short slot = 0; slot < inv.getCapacity(); slot++) {
                            ItemStack it = inv.getItemStack(slot);
                            if (it != null && !it.isEmpty()) {
                                contents.append(it.getItemId()).append("x").append(it.getQuantity()).append(", ");
                            }
                        }
                        SIM_LOGGER.debug("[SimTale] forceplant could not give {} seeds — inventory full (capacity={}). Contents: {}",
                                nearestNPC.name, inv.getCapacity(), contents.toString());
                        ctx.sendMessage(Message.raw("[SimTale] " + nearestNPC.name + "'s inventory is full — could not give seeds."));
                    }
                } else {
                    SIM_LOGGER.debug("[SimTale] forceplant: {} already has seed '{}', not adding more", nearestNPC.name, seed);
                }
            }

            RoutineAIComponent ai = store.getComponent(nearestNPC.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
            if (ai != null) {
                TransformComponent npcTransform = store.getComponent(nearestNPC.entityRef, TransformComponent.getComponentType());
                assert npcTransform != null;
                Vector3d npcPos = npcTransform.getPosition();

                /* Same registered-plot lookup handleWorkLogic uses: a Deco_Scarecrow lets her
                find farmland from anywhere, not just within scanning range of where she's
                standing right now.
                */
                FarmPostRegistry.FarmPost claimedPost =
                        FarmPostRegistry.claimNearest(world, npcPos.x, npcPos.y, npcPos.z, nearestNPC.entityId);
                Vector3d scanCenter = claimedPost != null
                        ? new Vector3d(claimedPost.postX() + 0.5, claimedPost.postY(), claimedPost.postZ() + 0.5)
                        : npcPos;

                Vector3i farmPos = NPCWorkHelper.scanForFarmland(scanCenter, world);
                SIM_LOGGER.debug("[SimTale] forceplant scan for {}: claimedPost={}, scanCenter=({},{},{}), farmPos={}, FarmlandRegistry.size={}",
                        nearestNPC.name, claimedPost, scanCenter.x, scanCenter.y, scanCenter.z, farmPos,
                        FarmlandRegistry.FARMLAND.size());
                if (farmPos != null) {
                    ai.targetBlockPosition = farmPos;
                    if (claimedPost != null) {
                        ai.claimedWorkPost = new Vector3i(claimedPost.postX(), claimedPost.postY(), claimedPost.postZ());
                    }
                    ai.currentTask = RoutineAIComponent.TaskType.MOVING_TO_WORK;
                    ai.forcedByDebug = true;
                    ai.taskStartTime = world.getTick();
                    store.putComponent(nearestNPC.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE, ai);
                    ctx.sendMessage(Message.translation("general.cmd.forceplant.success").param("name", nearestNPC.name).param("pos", farmPos.toString()));
                } else {
                    if (claimedPost != null) {
                        FarmPostRegistry.release(world, claimedPost.postX(), claimedPost.postY(), claimedPost.postZ(), nearestNPC.entityId);
                    }
                    ctx.sendMessage(Message.translation("general.cmd.forceplant.farmland_not_found").param("name", nearestNPC.name));
                }
            } else {
                ctx.sendMessage(Message.translation("general.cmd.forceplant.ai_inactive"));
            }
        }
    }

    private static class SetGenderSubCommand extends AbstractPlayerCommand {
        public SetGenderSubCommand() {
            super("setgender", "Opens the gender selection screen for the player");
        }

        @Override
        protected void execute(@Nonnull CommandContext ctx, @Nonnull Store<EntityStore> store,
                @Nonnull Ref<EntityStore> ref, @Nonnull PlayerRef playerRef, @Nonnull World world) {
            Player player = store.getComponent(ref, Player.getComponentType());
            if (player == null) {
                ctx.sendMessage(Message.raw("Error: Player not found."));
                return;
            }

            SimPlayerComponent simPlayer = store.getComponent(ref, SimTale.SIM_PLAYER_COMPONENT_TYPE);
            if (simPlayer == null) {
                simPlayer = SimPlayerPersistence.loadPlayer(playerRef.getUuid());
                if (simPlayer == null) {
                    simPlayer = new SimPlayerComponent(playerRef.getUuid());
                }
                store.addComponent(ref, SimTale.SIM_PLAYER_COMPONENT_TYPE, simPlayer);
            }

            player.getPageManager().openCustomPage(ref, store, new PlayerGenderPage(playerRef, player, simPlayer));
            ctx.sendMessage(Message.raw("Opening gender selection panel..."));
        }
    }
}
