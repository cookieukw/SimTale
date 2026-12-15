package com.cookieukw.SimTale.logic;

import com.cookieukw.SimTale.db.SimTaleLifecyclePersistence;

import com.hypixel.hytale.math.vector.Rotation3f;
import java.util.Locale;
import com.cookieukw.SimTale.SimTale;
import com.cookieukw.SimTale.ai.RoutineAIComponent;
import com.cookieukw.SimTale.ai.RoutineAIComponent.TaskType;
import com.cookieukw.SimTale.core.Child;
import com.cookieukw.SimTale.core.Gender;
import com.cookieukw.SimTale.core.NeedsHelper;
import com.cookieukw.SimTale.core.Mood;
import com.cookieukw.SimTale.core.Profession;
import com.cookieukw.SimTale.core.Relationship;
import com.cookieukw.SimTale.core.SimNPCComponent;
import com.cookieukw.SimTale.core.Trait;
import com.cookieukw.SimTale.core.lifecycle.GrowthComponent;
import com.cookieukw.SimTale.core.lifecycle.LifecycleManager;
import com.cookieukw.SimTale.core.lifecycle.ParentChildBond;
import com.cookieukw.SimTale.core.MerchantVisitorComponent;
import com.cookieukw.SimTale.systems.ChildCarryHelper;
import com.cookieukw.SimTale.db.SimNPCPersistence;
import com.cookieukw.SimTale.systems.NPCMovementHelper;
import com.cookieukw.SimTale.systems.RoutineAISystem;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import com.hypixel.hytale.component.Ref;
import com.hypixel.hytale.component.Store;
import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.protocol.packets.interface_.CustomPageLifetime;
import com.hypixel.hytale.protocol.packets.interface_.CustomUIEventBindingType;
import com.hypixel.hytale.protocol.packets.interface_.Page;
import com.hypixel.hytale.server.core.Message;
import com.hypixel.hytale.server.core.entity.AnimationUtils;
import com.hypixel.hytale.protocol.AnimationSlot;
import com.cookieukw.SimTale.core.NpcFreezeUtil;
import com.hypixel.hytale.server.core.entity.entities.Player;
import com.hypixel.hytale.server.core.entity.entities.player.pages.InteractiveCustomUIPage;
import com.hypixel.hytale.server.core.modules.entity.component.ActiveAnimationComponent;
import com.hypixel.hytale.server.core.modules.entity.component.BoundingBox;
import com.hypixel.hytale.server.core.modules.entity.component.TransformComponent;
import com.hypixel.hytale.server.core.ui.Anchor;
import com.hypixel.hytale.server.core.ui.Value;
import com.hypixel.hytale.server.core.ui.builder.EventData;
import com.hypixel.hytale.server.core.ui.builder.UICommandBuilder;
import com.hypixel.hytale.server.core.ui.builder.UIEventBuilder;
import com.hypixel.hytale.server.core.universe.PlayerRef;
import com.cookieukw.SimTale.core.WorldUtil;
import com.hypixel.hytale.server.core.universe.Universe;
import com.hypixel.hytale.server.core.universe.world.World;
import com.hypixel.hytale.server.core.universe.world.storage.EntityStore;
import com.hypixel.hytale.server.npc.components.NPCComponent;
import org.joml.Vector3d;
import com.hypixel.hytale.server.core.entity.entities.player.windows.ContainerWindow;
import com.hypixel.hytale.server.core.inventory.container.ItemContainer;
import com.hypixel.hytale.server.core.inventory.InventoryComponent;
import com.hypixel.hytale.server.core.inventory.ItemStack;
import com.cookieukw.SimTale.core.lifecycle.BabyCareManager;
import com.cookieukw.SimTale.core.RelationshipStatus;
import com.hypixel.hytale.protocol.AttachedToType;
import com.hypixel.hytale.protocol.ApplyLookType;
import com.hypixel.hytale.protocol.CanMoveType;
import com.hypixel.hytale.protocol.ClientCameraView;
import com.hypixel.hytale.protocol.Direction;
import com.hypixel.hytale.protocol.Position;
import com.hypixel.hytale.protocol.RotationType;
import com.hypixel.hytale.protocol.ServerCameraSettings;
import com.hypixel.hytale.protocol.ApplyMovementType;
import com.hypixel.hytale.protocol.PositionType;
import com.hypixel.hytale.protocol.packets.camera.SetServerCamera;

import java.util.Objects;
import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nonnull;

@SuppressWarnings("null")
public class NPCInteractionPage extends InteractiveCustomUIPage<String> {

    /** How close a non-guard must be for the interaction menu to offer Follow. Guards ignore
     *  this check, so they always expose the action (the "100% with guards" rule). */
    private static final double FOLLOW_MENU_RANGE_SQ = 6.0 * 6.0;
    /** MainPanel width (620) minus its 20 px horizontal padding on each side. */
    private static final int SINGLE_ACTION_BUTTON_WIDTH = 580;

    private final SimNPCComponent npc;
    private final Player player;
    private final PlayerRef playerRefComp;
    private Rotation3f originalRotation;
    private final UUID interactionSessionId = UUID.randomUUID();
    private Mood lastRenderedMood;
    private static final Set<NPCInteractionPage> OPEN_PAGES = ConcurrentHashMap.newKeySet();

    public NPCInteractionPage(@Nonnull PlayerRef playerRefComp, Player player, SimNPCComponent npc) {
        BuilderCodec<String> codec = BuilderCodec.builder(String.class, String::new).build();
        super(playerRefComp, CustomPageLifetime.CanDismiss, codec);
        this.npc = npc;
        this.player = player;
        this.playerRefComp = playerRefComp;
    }

    /**
     * Toggled at runtime with {@code /simtale camdebug}. When on, every camera setup dumps its
     * inputs and computed values to the player's chat and to the server console.
     */
    public static boolean CAMERA_DEBUG = false;

    /** Sends a debug line to the player and mirrors it to the console. */
    private void debug(String line) {
        if (!CAMERA_DEBUG) return;
        playerRefComp.sendMessage(Message.raw("[cam] " + line));
        HytaleLogger.forEnclosingClass().atInfo().log("[SimTale-CAM] " + line);
    }

    private static String fmt(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private void applyNpcCloseUpCamera(Ref<EntityStore> playerRef, Store<EntityStore> store) {
        if (npc == null || npc.entityRef == null || !npc.entityRef.isValid()) {
            debug("ABORTOU: npc/entityRef nulo ou invalido");
            return;
        }

        TransformComponent pTrans = store.getComponent(playerRef, TransformComponent.getComponentType());
        TransformComponent nTrans = store.getComponent(npc.entityRef, TransformComponent.getComponentType());

        if (pTrans == null || nTrans == null) {
            debug("ABORTOU: transform nulo (player=" + (pTrans != null) + " npc=" + (nTrans != null) + ")");
            return;
        }

        // Save original player rotation to restore it later
        this.originalRotation = new Rotation3f(pTrans.getRotation());

        Vector3d pPos = pTrans.getPosition();
        Vector3d nPos = nTrans.getPosition();

        // Vector from NPC to player
        double dx = pPos.x - nPos.x;
        double dz = pPos.z - nPos.z;
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 0.01) {
            dx = 0.0;
            dz = 1.0;
            length = 1.0;
        }

        // Normalized vector from NPC to player
        double ux = dx / length;
        double uz = dz / length;

        // Perpendicular vector (pointing to the right of the NPC-to-player vector)
        double rx = -uz;

        /* Head height read from the actual bounding box instead of a hardcoded 1.45. The mod
        spawns babies, toddlers and children at reduced scale, and on those the fixed value
        aimed the camera well above the head. Same source PlumbobSystem already uses.
        */
        double headHeight = 1.45;
        BoundingBox npcBox = store.getComponent(npc.entityRef, BoundingBox.getComponentType());
        if (npcBox != null) {
            headHeight = npcBox.getBoundingBox().height() * 0.8;
        }

        /* Camera position: 2.0 meters from NPC towards player, offset by 0.55 meters to the right
        This shifts the NPC to the left side of the player's screen
        */
        double camX = nPos.x + ux * 2.0 + rx * 0.55;
        double camZ = nPos.z + uz * 2.0 + ux * 0.55;
        double camY = nPos.y + headHeight;

        // Target (where the camera is looking): NPC's head
        double targetX = nPos.x;
        double targetY = nPos.y + headHeight;
        double targetZ = nPos.z;

        // Direction vector from camera to NPC head
        double dirX = targetX - camX;
        double dirY = targetY - camY;
        double dirZ = targetZ - camZ;
        double sqrt = Math.sqrt(dirX * dirX + dirZ * dirZ);

        /* Yaw and Pitch in RADIANS.

        protocol.Direction is radians, not degrees: PlayerInput$SetHead reads Direction's
        yaw/pitch/roll straight into Rotation3f.set(f,f,f) with no unit conversion, and
        Rotation3f is radians everywhere in this codebase. Of the 55 server classes that
        touch Direction, only 3 convert units, and none of those are rotation-related.

        This used to call Math.toDegrees(), so a yaw of 1.5 rad was sent as 85.9 — read back
        as 85.9 radians, i.e. ~13.7 full turns. That is why the camera never pointed at the NPC.
        Hytale's forward axis is -Z, so to look along (dirX, dirZ) the yaw is atan2 of the
        NEGATED direction. With atan2(dirX, dirZ) the camera was aimed exactly 180° away —
        which is why the shot was an empty field with the NPC behind the lens.

        Two independent symptoms pinned this down: the camera never framed the NPC, and the
        NPC-facing code below (same convention) left the NPC with its back to the player.
        A self-consistency check on atan2 alone cannot catch this: inverting the angle
        reproduces the input vector either way. Only the engine's axis convention decides.
        */
        double yaw = Math.atan2(-dirX, -dirZ);
        double pitch = Math.atan2(dirY, sqrt);

        ServerCameraSettings settings = new ServerCameraSettings();
        settings.isFirstPerson = false;
        
        // Use custom camera position and rotation in the world (not attached to any entity)
        settings.attachedToType = AttachedToType.None;
        settings.positionType = PositionType.Custom;
        settings.position = new Position(camX, camY, camZ);
        
        settings.rotationType = RotationType.Custom;
        settings.rotation = new Direction((float) yaw, (float) pitch, 0f);

        // Smooth cinematic transition
        settings.positionLerpSpeed = 0.15f;
        settings.rotationLerpSpeed = 0.15f;

        // UI mode camera settings: lock orientation to the server-defined rotation
        settings.applyLookType = ApplyLookType.Rotation;
        settings.canMoveType = CanMoveType.AttachedToLocalPlayer;
        settings.applyMovementType = ApplyMovementType.CharacterController;

        /* Pitch input is disabled because applyLookType already pins the orientation to the
        server-sent rotation; leaving it on just lets the client fight that.

        NOTE: do NOT set skipCharacterPhysics here. It was tried once to stop the camera
        drifting and it dropped the player through the world — the resulting void death
        opened the death screen, which dismissed this page from inside Store.tick. The drift
        it was meant to fix was really the degrees/radians bug above.
        */
        settings.allowPitchControls = false;

        // Hide default UI overlays
        settings.displayCursor = false;
        settings.displayReticle = false;
        settings.hideHeldItem = true;

        if (CAMERA_DEBUG) {
            debug("NPC  pos=(" + fmt(nPos.x) + ", " + fmt(nPos.y) + ", " + fmt(nPos.z) + ")  head=+" + fmt(headHeight));
            debug("PLR  pos=(" + fmt(pPos.x) + ", " + fmt(pPos.y) + ", " + fmt(pPos.z) + ")  dist=" + fmt(length));
            debug("CAM  pos=(" + fmt(camX) + ", " + fmt(camY) + ", " + fmt(camZ) + ")");
            debug("ALVO pos=(" + fmt(targetX) + ", " + fmt(targetY) + ", " + fmt(targetZ) + ")");
            debug("DIR  (" + fmt(dirX) + ", " + fmt(dirY) + ", " + fmt(dirZ) + ")  distH=" + fmt(sqrt));
            debug("YAW  " + fmt(yaw) + " rad  =  " + fmt(Math.toDegrees(yaw)) + " graus");
            debug("PIT  " + fmt(pitch) + " rad  =  " + fmt(Math.toDegrees(pitch)) + " graus");
            /* Both axis conventions are printed because a self-consistency check cannot tell
            them apart — inverting atan2 reproduces the input vector for either one. Look at
            the game: whichever line matches what you actually see is the engine's.
            */
            double fxA = Math.sin(yaw), fzA = Math.cos(yaw);
            double dotA = sqrt < 1e-6 ? 0 : (fxA * dirX + fzA * dirZ) / sqrt;
            debug("CONV +Z: forward=(" + fmt(fxA) + ", " + fmt(fzA) + ")  dot=" + fmt(dotA));
            debug("CONV -Z: forward=(" + fmt(-fxA) + ", " + fmt(-fzA) + ")  dot=" + fmt(-dotA)
                    + "   <- convencao em uso agora");
        }

        playerRefComp.getPacketHandler().writeNoCache(
            new SetServerCamera(ClientCameraView.Custom, true, settings)
        );
        debug("pacote SetServerCamera enviado (Custom, enabled=true)");
    }

    private void resetNpcCamera() {
        playerRefComp.getPacketHandler().writeNoCache(
            new SetServerCamera(ClientCameraView.Custom, false, null)
        );
    }

    /**
     * Puts the player's own rotation back where it was before the close-up.
     * <p>
     * {@code originalRotation} was being captured in {@link #applyNpcCloseUpCamera} and then
     * never read — the field was dead and the player was left facing wherever the dialogue
     * had turned them.
     */
    private void restorePlayerRotation(Ref<EntityStore> playerRef, Store<EntityStore> store) {
        if (originalRotation == null) return;

        TransformComponent pTrans = store.getComponent(playerRef, TransformComponent.getComponentType());
        if (pTrans == null) return;

        /* teleportRotation mutates the live component in place and flags it for sync.
        store.putComponent() must NOT be used here: onDismiss can fire from inside a system
        tick (the death screen opens a page over this one), and any structural store write
        during processing throws "Store is currently processing!".
        */
        pTrans.teleportRotation(originalRotation);
        originalRotation = null;
    }

    /**
     * Hands the Movement animation slot back to the engine.
     * <p>
     * {@code build()} pins that slot to "Idle" so the NPC stops its walk cycle while the
     * dialogue is open. The Movement slot is what drives locomotion animation, so leaving it
     * pinned meant that from the first interaction onward the NPC's body kept being moved by
     * the AI while its legs stayed frozen in the idle pose — the "sliding on ice" bug, which
     * is exactly why it only ever affected NPCs that had been talked to at least once.
     */
    private void releaseMovementAnimation(Store<EntityStore> store) {
        if (npc == null || npc.entityRef == null || !npc.entityRef.isValid()) return;

        /* stopAnimation() alone is not enough: it stops playback but leaves the slot's entry in
        ActiveAnimationComponent still pointing at "Idle", so the NPC's legs stayed in the
        idle pose while the AI kept moving its body. That component is pure runtime state,
        which is why leaving and re-entering the world "fixed" the NPC.

        This is the same clearing sequence MoodAnimationSystem uses for the Face slot, minus
        the commandBuffer write: store.getComponent returns the live instance, so nulling the
        entry mutates it directly (and onDismiss cannot do structural store writes anyway).
        */
        ActiveAnimationComponent animComp =
                store.getComponent(npc.entityRef, ActiveAnimationComponent.getComponentType());
        if (animComp != null) {
            animComp.getActiveAnimations()[AnimationSlot.Movement.ordinal()] = null;
        }
        AnimationUtils.playAnimation(npc.entityRef, AnimationSlot.Movement, null, store);
    }

    private void freezeNpc(Store<EntityStore> store) {
        if (npc != null) NpcFreezeUtil.freeze(store, npc.entityRef);
    }

    private void unfreezeNpc(Store<EntityStore> store) {
        if (npc != null) NpcFreezeUtil.unfreeze(store, npc.entityRef);
    }

    @Override
    public void build(@Nonnull Ref<EntityStore> playerRef, @Nonnull UICommandBuilder commandBuilder, @Nonnull UIEventBuilder eventBuilder, @Nonnull Store<EntityStore> store) {
        if (npc != null) {
            npc.isInteractingViaUI = true;
            /* RoutineAISystem re-applies the facing every tick from this; a one-shot rotation
            gets steered away by the role's own Idle motion.
            */
            npc.uiInteractionPlayer = playerRefComp.getUuid();
            npc.uiInteractionSession = interactionSessionId;
            if (npc.entityRef != null && npc.entityRef.isValid()) {
                // 1. Rotate NPC to face the player
                TransformComponent pTrans = store.getComponent(playerRef, TransformComponent.getComponentType());
                TransformComponent nTrans = store.getComponent(npc.entityRef, TransformComponent.getComponentType());
                if (pTrans != null && nTrans != null) {
                    Vector3d pPos = pTrans.getPosition();
                    Vector3d nPos = nTrans.getPosition();
                    double dx = pPos.x - nPos.x;
                    double dz = pPos.z - nPos.z;
                    /* Same -Z forward convention as the camera: without the negation the NPC
                    turned its back on the player instead of facing them.
                    */
                    double yaw = Math.atan2(-dx, -dz);
                    /* In-place mutation, no store.putComponent(): build() also runs inside a
                    system tick when a page is opened from one (see unfreezeNpc).
                    */
                    nTrans.teleportRotation(new Rotation3f(0f, (float) yaw, 0f));
                }
                
                // 2. Reset NPC movement animation to Idle
                AnimationUtils.playAnimation(npc.entityRef, AnimationSlot.Movement, "Idle", store);

                /* 3. Cancel any pending movement BEFORE freezing.
                The NPC keeps its leash point (its walk destination) while frozen. On
                unfreeze the engine resumes gliding toward that stale point, but the walk
                animation has been replaced by Idle above — which reads in-game as the NPC
                sliding around on ice. clearMoveTarget pins the leash to where it is standing.
                */
                RoutineAIComponent ai = store.getComponent(npc.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
                if (ai != null) {
                    NPCMovementHelper.clearMoveTarget(npc.entityRef, ai);
                    ai.currentTask = RoutineAIComponent.TaskType.IDLE;
                    ai.targetBlockPosition = null;
                    ai.socializeTargetId = null;
                    ai.socializeHost = false;
                    ai.wanderTimer = 0;
                }

                // 4. Freeze NPC visually and logically
                freezeNpc(store);
            }
            applyNpcCloseUpCamera(playerRef, store);
        }

        /* Clear any active chat conversation so the timeout system doesn't
        fire "You seem distracted" while the player is using the UI
        */
        if (npc != null) {
            npc.currentConversationPartner = null;
        }

        commandBuilder.append("NPCInteraction/NPCInteraction.ui");

        if (npc == null) {
            // Was an `assert`, which is disabled at runtime; the page then NPE'd on the next line.
            return;
        }

        if (InteractionManager.isNpcAChild(npc) && (npc.profession == null || !npc.profession.isSafeForChildren())) {
            npc.profession = Profession.UNEMPLOYED;
            SimNPCPersistence.saveNPC(npc);
        }

        /*
         * The profile is backed by the saved profession field, not inferred from equipment.
         * A Hunter can retain her bow after an older/partial save says UNEMPLOYED, so reconcile
         * that specific, unambiguous equipment signal once when the profile is opened.
         */
        if (!InteractionManager.isNpcAChild(npc)
                && (npc.profession == null || npc.profession == Profession.UNEMPLOYED)
                && npc.entityRef != null && npc.entityRef.isValid()) {
            ItemStack heldItem = InventoryComponent.getItemInHand(store, npc.entityRef);
            if (heldItem != null && !heldItem.isEmpty()
                    && Profession.fromItemId(heldItem.getItemId()) == Profession.HUNTER) {
                npc.profession = Profession.HUNTER;
                SimNPCPersistence.saveNPC(npc);
            }
        }

        commandBuilder.set("#NpcName.Text", npc.name);

        String activeProfessionIcon = InteractionManager.isNpcAChild(npc)
                ? "#ProfessionDefaultIcon" : professionIconSelector(npc.profession);
        for (String icon : List.of(
                "#ProfessionDefaultIcon", "#ProfessionUnemployedIcon", "#ProfessionMinerIcon",
                "#ProfessionFarmerIcon", "#ProfessionFishermanIcon", "#ProfessionLumberjackIcon",
                "#ProfessionGuardIcon", "#ProfessionExplorerIcon", "#ProfessionBuilderIcon",
                "#ProfessionHunterIcon", "#ProfessionMerchantIcon")) {
            commandBuilder.set(icon + ".Visible", icon.equals(activeProfessionIcon));
        }

        
        if (InteractionManager.isNpcAChild(npc)) {
            GrowthComponent gc = (npc.entityId != null) ? SimTaleLifecyclePersistence.load("child_" + npc.entityId, GrowthComponent.class) : null;
            Message stageName = (gc != null && gc.stage != null)
                ? Message.translation("ui.stage." + gc.stage.name().toLowerCase())
                : Message.translation("ui.stage.child");
            commandBuilder.set("#NpcProfession.TextSpans", stageName);
        } else {
            Message profMsg = npc.profession != null && npc.profession != Profession.UNEMPLOYED 
                ? Message.translation("ui.prof." + npc.profession.name().toLowerCase()) 
                : Message.translation("ui.prof.unemployed");
            commandBuilder.set("#NpcProfession.TextSpans", profMsg);
        }
        
        renderMood(commandBuilder, npc.getMood());
        OPEN_PAGES.add(this);

        // --- Info Panel Static UI Overrides ---
        commandBuilder.set("#InfoHeader.TextSpans", Message.translation("ui.traits"));
        commandBuilder.set("#ChatButtonText.TextSpans", Message.translation("ui.button.chat"));
        commandBuilder.set("#JokeButtonText.TextSpans", Message.translation("ui.button.joke"));
        commandBuilder.set("#FlirtButtonText.TextSpans", Message.translation("ui.button.flirt"));
        commandBuilder.set("#GiftButtonText.TextSpans", Message.translation("ui.button.gift"));
        commandBuilder.set("#ChildGiftButtonText.TextSpans", Message.translation("ui.button.gift"));
        /* Your own child gets "Scold" where everyone else gets "Insult". Same button, because the
        slot is the same social gesture — but insulting your daughter and insulting a stranger
        are not the same act, and the panel should not pretend they are.
        */
        boolean ownChild = ParentChildBond.isChildOf(npc, playerRefComp.getUuid());
        commandBuilder.set("#InsultButtonText.TextSpans",
                Message.translation(ownChild ? "ui.button.scold" : "ui.button.insult"));
        commandBuilder.set("#AssignProfessionButtonText.TextSpans", Message.translation("ui.button.prof"));
        commandBuilder.set("#PregnancyButtonText.TextSpans", Message.translation("ui.button.pregnancy"));

        // Render the three personality traits as individual chips, matching the reference layout.
        List<Trait> visibleTraits = npc.personality != null && npc.personality.traits != null
                ? new ArrayList<>(npc.personality.traits) : new ArrayList<>();
        visibleTraits.sort(Comparator.comparing(Trait::name));
        String[] traitLabels = {"#NpcTraits", "#NpcTrait2", "#NpcTrait3"};
        String[] traitChips = {"#TraitChip1", "#TraitChip2", "#TraitChip3"};
        for (int i = 0; i < traitLabels.length; i++) {
            boolean present = i < visibleTraits.size();
            commandBuilder.set(traitChips[i] + ".Visible", i < 3 && (present || i == 0));
            commandBuilder.set(traitLabels[i] + ".TextSpans", present
                    ? Message.translation("ui.trait." + visibleTraits.get(i).name().toLowerCase())
                    : Message.raw(i == 0 ? "—" : ""));
        }
        
        // Preferences
        if (npc.preferences != null) {
            List<String> allLikes = new ArrayList<>();
            if (npc.preferences.getFavoriteFoods() != null) allLikes.addAll(npc.preferences.getFavoriteFoods());
            if (npc.preferences.getFavoriteItems() != null) allLikes.addAll(npc.preferences.getFavoriteItems());

            List<String> allHates = new ArrayList<>();
            if (npc.preferences.getHatedFoods() != null) allHates.addAll(npc.preferences.getHatedFoods());
            if (npc.preferences.getHatedItems() != null) allHates.addAll(npc.preferences.getHatedItems());

            // Likes, hates, hobby and profession are shown as items now.
            buildShowcase(commandBuilder, npc, allLikes, allHates);

            String seasonKey = "season." + (npc.preferences.getFavoriteSeason() != null ? npc.preferences.getFavoriteSeason().name().toLowerCase() : "spring");
            commandBuilder.set("#NpcSeason.TextSpans", Message.translation("ui.season").insert(Message.raw(" ")).insert(Message.translation("ui." + seasonKey)));
        }
        
        /* Outside the preferences block on purpose: needs exist even for an NPC whose personality
        data failed to load, and that is exactly when knowing it is starving matters most.
        */
        buildNeedsLine(commandBuilder, npc);

        GrowthComponent npcGrowth = (npc.entityId != null)
                ? SimTaleLifecyclePersistence.load("child_" + npc.entityId, GrowthComponent.class)
                : null;
        boolean isOwnChild = ownChild
                || (npcGrowth != null && (playerRefComp.getUuid().equals(npcGrowth.motherId) || playerRefComp.getUuid().equals(npcGrowth.fatherId)));

        Relationship rel = npc.getRelationship(playerRefComp.getUuid());
        Message statusMsg;
        if (isOwnChild) {
            Gender gender = npc.gender;
            if (gender == null && npcGrowth != null) {
                gender = npcGrowth.gender;
            }
            if (gender == Gender.MALE) {
                statusMsg = Message.translation("ui.rel.son");
            } else if (gender == Gender.FEMALE) {
                statusMsg = Message.translation("ui.rel.daughter");
            } else {
                statusMsg = Message.translation("ui.rel.child");
            }
        } else {
            statusMsg = Message.translation("ui.rel." + rel.getStatusName().toLowerCase());
        }
        commandBuilder.set("#NpcRelationship.TextSpans", statusMsg);

        int relAffinity = Math.clamp(rel.affinity, 0, 100);
        commandBuilder.set("#RelationshipBarFill.Value", relAffinity / 100.0f);
        commandBuilder.set("#RelationshipPercent.TextSpans", Message.raw(relAffinity + "%"));

        // --- Family Info Panel Population ---
        Message parentsMsg;
        if (npcGrowth != null) {
            String motherName = getParentName(npcGrowth.motherId);
            String fatherName = getParentName(npcGrowth.fatherId);
            String parentsStr;
            if (motherName != null && fatherName != null) {
                parentsStr = motherName + " & " + fatherName;
            } else
                parentsStr = Objects.requireNonNullElseGet(motherName, () -> Objects.requireNonNullElse(fatherName, "—"));
            parentsMsg = Message.translation("ui.parents").insert(Message.raw(" " + parentsStr));
        } else {
            parentsMsg = Message.translation("ui.parents").insert(Message.raw(" —"));
        }
        commandBuilder.set("#NpcFamilyParents.TextSpans", parentsMsg);

        Message childrenMsg = Message.translation("ui.children").insert(Message.raw(" "));
        if (npc.family.children == null || npc.family.children.isEmpty()) {
            childrenMsg = childrenMsg.insert(Message.raw("—"));
        } else {
            boolean first = true;
            for (Child c : npc.family.children) {
                if (c.id == null) continue;
                if (!first) childrenMsg = childrenMsg.insert(Message.raw(", "));
                GrowthComponent gc = SimTaleLifecyclePersistence.load("child_" + c.id, GrowthComponent.class);
                Message stageName = gc != null 
                    ? Message.translation("ui.stage." + gc.stage.name().toLowerCase()) 
                    : Message.translation("ui.stage.adult");
                childrenMsg = childrenMsg.insert(Message.raw(c.name + " (")).insert(stageName).insert(Message.raw(")"));
                first = false;
            }
            if (first) childrenMsg = childrenMsg.insert(Message.raw("—"));
        }
        commandBuilder.set("#NpcFamilyChildren.TextSpans", childrenMsg);

        // --- Child Verification to Hide Flirt Button ---
        boolean isChild = false;
        if (npc.entityRef != null) {
            NPCComponent npcEntity =
                store.getComponent(npc.entityRef, Objects.requireNonNull(NPCComponent.getComponentType()));
            if (npcEntity != null && npcEntity.getRoleName() != null && npcEntity.getRoleName().toLowerCase().contains("child")) {
                isChild = true;
            }
        }
        for (GrowthComponent child : LifecycleManager.ACTIVE_CHILDREN) {
            if (npc.entityId != null && npc.entityId.equals(child.childId) && !child.isAdult()) {
                isChild = true;
                break;
            }
        }

        commandBuilder.set("#AssignProfessionButton.Visible", !isChild);
        commandBuilder.set("#ButtonRow2.Visible", !isChild);
        commandBuilder.set("#GiftButton.Visible", !isChild);
        commandBuilder.set("#ChildActionRow.Visible", isChild);
        commandBuilder.set("#ButtonRow5.Visible", !isChild);
        if (isChild) {
            commandBuilder.set("#FlirtButton.Visible", false);
        }

        /* Carrying is offered only for the player's own small children, and only while she is not
        already on somebody's shoulders — the button would otherwise promise a second pick-up
        that ChildCarryHelper refuses.
        */
        boolean canCarry = ChildCarryHelper.isCarriable(npc, playerRefComp.getUuid())
                && !ChildCarryHelper.isBeingCarried(store, npc);
        commandBuilder.set("#CarryButton.Visible", canCarry && !isChild);
        commandBuilder.set("#ChildCarryRow.Visible", isChild && canCarry);
        commandBuilder.set("#ChildCarryButton.Visible", isChild && canCarry);
        if (canCarry) {
            if (isChild) {
                eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#ChildCarryButton",
                        new EventData().append("button", "CarryButton"), false);
            } else {
                eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#CarryButton",
                        new EventData().append("button", "CarryButton"), false);
            }
        }

        if (isChild) {
            commandBuilder.set("#PregnancyButton.Visible", false);
        }
        if (!isChild && npc.pregnancy != null && npc.pregnancy.pregnant) {
            commandBuilder.set("#PregnancyButton.Visible", true);
        }

        boolean isMarried = rel.status == RelationshipStatus.MARRIED;
        commandBuilder.set("#InventoryButton.Visible", isMarried);
        boolean isMerchant = npc.entityRef != null
                && store.getComponent(npc.entityRef, SimTale.MERCHANT_VISITOR_COMPONENT_TYPE) != null;
        commandBuilder.set("#TradeButton.Visible", isMerchant);
        if (isMerchant) {
            commandBuilder.set("#TradeButtonText.TextSpans", Message.translation("ui.button.trade"));
        }

        /* Kiss is a deeper gesture than Flirt: only offered once the relationship already reads
        as a real couple, same bar isRomantic() elsewhere uses for PARTNER/ENGAGED/MARRIED.
        */
        boolean canKiss = !isChild
                && (rel.status == RelationshipStatus.PARTNER
                    || rel.status == RelationshipStatus.ENGAGED
                    || rel.status == RelationshipStatus.MARRIED);
        commandBuilder.set("#KissButton.Visible", canKiss);
        commandBuilder.set("#ButtonRow3.Visible", canKiss);
        if (canKiss) {
            Anchor kissAnchor = new Anchor();
            kissAnchor.setWidth(Value.of(SINGLE_ACTION_BUTTON_WIDTH));
            kissAnchor.setHeight(Value.of(46));
            commandBuilder.setObject("#KissButton.Anchor", kissAnchor);
        }
        boolean isPregnant = !isChild && npc.pregnancy != null && npc.pregnancy.pregnant;
        commandBuilder.set("#ButtonRow4.Visible", isMarried || isPregnant || isMerchant);

        boolean showInventory = isMarried;
        boolean showPregnancy = isPregnant;
        if ((showInventory ^ showPregnancy) && !isMerchant) {
            Anchor singleUtilityAnchor = new Anchor();
            singleUtilityAnchor.setWidth(Value.of(SINGLE_ACTION_BUTTON_WIDTH));
            singleUtilityAnchor.setHeight(Value.of(46));
            commandBuilder.setObject(showInventory
                    ? "#InventoryButton.Anchor"
                    : "#PregnancyButton.Anchor", singleUtilityAnchor);
        }

        /* Follow is a menu action, not a hidden command: guards always expose it, everyone else
        only while close enough for the request to make sense. The check is re-run on click, so
        a page left open while the player walks away cannot start a remote follow.
        */
        RoutineAIComponent followAi = npc.entityRef != null
                ? store.getComponent(npc.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE)
                : null;
        boolean inDeathFlow = followAi != null
                && (followAi.currentTask == TaskType.DYING
                    || followAi.currentTask == TaskType.DEAD
                    || followAi.currentTask == TaskType.REAPING);
        boolean canFollow = followAi != null && !npc.isReaper && !inDeathFlow
                && (npc.profession == Profession.GUARD || isPlayerNear(store, playerRef));
        boolean followingPlayer = canFollow
                && playerRefComp.getUuid().equals(followAi.followPlayerId);
        commandBuilder.set("#FollowButton.Visible", canFollow && !isChild);
        commandBuilder.set("#ChildFollowButton.Visible", canFollow && isChild);
        if (canFollow) {
            Message followLabel = Message.translation(
                    followingPlayer ? "ui.button.stop_follow" : "ui.button.follow");
            commandBuilder.set("#FollowButtonText.TextSpans", followLabel);
            commandBuilder.set("#ChildFollowButtonText.TextSpans", followLabel);
            if (isChild) {
                eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#ChildFollowButton",
                        new EventData().append("button", "FollowButton"), false);
            }
        }
        boolean actionsPaired = canFollow && !isChild;
        if (!actionsPaired) {
            Anchor followAnchor = new Anchor();
            followAnchor.setWidth(Value.of(SINGLE_ACTION_BUTTON_WIDTH));
            followAnchor.setHeight(Value.of(46));
            commandBuilder.setObject("#FollowButton.Anchor", followAnchor);

            Anchor professionAnchor = new Anchor();
            professionAnchor.setWidth(Value.of(SINGLE_ACTION_BUTTON_WIDTH));
            professionAnchor.setHeight(Value.of(46));
            commandBuilder.setObject("#AssignProfessionButton.Anchor", professionAnchor);
        }

        // Insult is the final action and always occupies a full row to make the destructive choice distinct.
        Anchor insultAnchor = new Anchor();
        insultAnchor.setWidth(Value.of(SINGLE_ACTION_BUTTON_WIDTH));
        insultAnchor.setHeight(Value.of(46));
        commandBuilder.setObject("#InsultButton.Anchor", insultAnchor);

        // --- Button Event Bindings ---
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#ChatButton", new EventData().append("button", "ChatButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#JokeButton", new EventData().append("button", "JokeButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#FlirtButton", new EventData().append("button", "FlirtButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#KissButton", new EventData().append("button", "KissButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#InsultButton", new EventData().append("button", "InsultButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#GiftButton", new EventData().append("button", "GiftButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#ChildGiftButton", new EventData().append("button", "GiftButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#AssignProfessionButton", new EventData().append("button", "AssignProfessionButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#PregnancyButton", new EventData().append("button", "PregnancyButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#InventoryButton", new EventData().append("button", "InventoryButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#TradeButton", new EventData().append("button", "TradeButton"), false);
        eventBuilder.addEventBinding(CustomUIEventBindingType.Activating, "#FollowButton", new EventData().append("button", "FollowButton"), false);
    }

    /**
     * Resolves a profession icon without making future enum additions depend on an asset path.
     * Unknown or null professions use the generic briefcase icon declared in the UI.
     */
    private static String professionIconSelector(Profession profession) {
        if (profession == null) return "#ProfessionUnemployedIcon";
        return switch (profession) {
            case UNEMPLOYED -> "#ProfessionUnemployedIcon";
            case MINER -> "#ProfessionMinerIcon";
            case FARMER -> "#ProfessionFarmerIcon";
            case FISHERMAN -> "#ProfessionFishermanIcon";
            case LUMBERJACK -> "#ProfessionLumberjackIcon";
            case GUARD -> "#ProfessionGuardIcon";
            case EXPLORER -> "#ProfessionExplorerIcon";
            case BUILDER -> "#ProfessionBuilderIcon";
            case HUNTER -> "#ProfessionHunterIcon";
            case MERCHANT -> "#ProfessionMerchantIcon";
            default -> "#ProfessionDefaultIcon";
        };
    }

    /** Proximity gate for the Follow action; guards bypass it in {@link #build}. */
    private boolean isPlayerNear(Store<EntityStore> store, Ref<EntityStore> playerRef) {
        if (npc == null || npc.entityRef == null || !npc.entityRef.isValid()) {
            return false;
        }
        TransformComponent playerTransform = store.getComponent(playerRef,
                TransformComponent.getComponentType());
        TransformComponent npcTransform = store.getComponent(npc.entityRef,
                TransformComponent.getComponentType());
        return playerTransform != null && npcTransform != null
                && playerTransform.getPosition().distanceSquared(npcTransform.getPosition())
                    <= FOLLOW_MENU_RANGE_SQ;
    }

    @Override
    public void handleDataEvent(@Nonnull Ref<EntityStore> storeRef, @Nonnull Store<EntityStore> store, @Nonnull String eventData) {
        HytaleLogger.forEnclosingClass().atInfo().log("SimTale [DEBUG UI EVENT]: payload = " + eventData);
        
        player.getPageManager().setPage(storeRef, store, Page.None);

        if (npc.name.equals("Dona Morte")) {
            RoutineAIComponent reaperAi = store.getComponent(npc.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
            if (reaperAi != null && reaperAi.currentTask == TaskType.REAPING && reaperAi.dyingEntityId != null) {
                if (Math.random() < 0.5) {
                    playerRefComp.sendMessage(Message.raw("Grim Reaper nodded. The life was spared... this time."));
                    World w = WorldUtil.fromEntityRef(storeRef);
                    if (w != null) {
                        Ref<EntityStore> dyingRef = w.getEntityStore().getRefFromUUID(reaperAi.dyingEntityId);
                        if (dyingRef != null) {
                            SimNPCComponent dyingNpc = store.getComponent(dyingRef, SimTale.SIM_NPC_COMPONENT_TYPE);
                            if (dyingNpc != null) {
                                NeedsHelper.setNeed(null, dyingNpc.entityRef, NeedsHelper.HUNGER_ID, 50f);
                                store.putComponent(dyingRef, SimTale.SIM_NPC_COMPONENT_TYPE, dyingNpc);
                            }
                            RoutineAIComponent dyingAi = store.getComponent(dyingRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
                            if (dyingAi != null) {
                                dyingAi.currentTask = TaskType.IDLE;
                                store.putComponent(dyingRef, SimTale.ROUTINE_AI_COMPONENT_TYPE, dyingAi);
                                AnimationUtils.playAnimation(dyingRef, AnimationSlot.Action, "Characters/Animations/Actions/Idle.blockyanim", "Idle", store);
                            }
                        }
                    }
                    if (w != null) {
                        TransformComponent t = store.getComponent(npc.entityRef, TransformComponent.getComponentType());
                        if (t != null) {
                            t.setPosition(new Vector3d(0, -1000, 0));
                            store.putComponent(npc.entityRef, TransformComponent.getComponentType(), t);
                        }
                    }
                } else {
                    playerRefComp.sendMessage(Message.raw("Grim Reaper coldly ignored you..."));
                    reaperAi.reapTimer = 0;
                    store.putComponent(npc.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE, reaperAi);
                }
            }
            return;
        }

        if (eventData.contains("ChatButton")) {
            Message resp = InteractionManager.performInteraction(npc, playerRefComp.getUuid(), playerRefComp, InteractionType.FRIENDLY);
            playerRefComp.sendMessage(resp);
        } else if (eventData.contains("JokeButton")) {
            Message resp = InteractionManager.performInteraction(npc, playerRefComp.getUuid(), playerRefComp, InteractionType.FUNNY);
            playerRefComp.sendMessage(resp);
        } else if (eventData.contains("FlirtButton")) {
            Message resp = InteractionManager.performInteraction(npc, playerRefComp.getUuid(), playerRefComp, InteractionType.ROMANTIC);
            playerRefComp.sendMessage(resp);
        } else if (eventData.contains("KissButton")) {
            Message resp = InteractionManager.performInteraction(npc, playerRefComp.getUuid(), playerRefComp, InteractionType.KISS);
            playerRefComp.sendMessage(resp);
        } else if (eventData.contains("InsultButton")) {
            /* Resolved here rather than trusted from the label: the page could have been built
            before the child grew up, and the two paths score very differently.
            */
            InteractionType type = ParentChildBond.isChildOf(npc, playerRefComp.getUuid())
                    ? InteractionType.SCOLD
                    : InteractionType.MEAN;
            Message resp = InteractionManager.performInteraction(npc, playerRefComp.getUuid(), playerRefComp, type);
            playerRefComp.sendMessage(resp);
        } else if (eventData.contains("GiftButton")) {
            Message resp = InteractionManager.performInteraction(npc, playerRefComp.getUuid(), playerRefComp, InteractionType.GIFT);
            playerRefComp.sendMessage(resp);
        } else if (eventData.contains("AssignProfessionButton")) {
            Message resp = InteractionManager.performInteraction(npc, playerRefComp.getUuid(), playerRefComp, InteractionType.ASSIGN_PROFESSION);
            playerRefComp.sendMessage(resp);
        } else if (eventData.contains("PregnancyButton")) {
            player.getPageManager().openCustomPage(storeRef, store, new NPCPregnancyPage(playerRefComp, player, npc));
        } else if (eventData.contains("CarryButton")) {
            /* Closes the panel: the child is about to be on the player's shoulders, and leaving a
            screen open about someone who is now riding you reads as broken.
            */
            player.getPageManager().setPage(storeRef, store, Page.None);
            ChildCarryHelper.pickUp(store, storeRef, playerRefComp, npc);
        } else if (eventData.contains("InventoryButton")) {
            openNpcInventory(storeRef, store);
        } else if (eventData.contains("TradeButton")) {
            player.getPageManager().openCustomPage(storeRef, store,
                    new MerchantTradePage(playerRefComp, npc.entityRef));
        } else if (eventData.contains("FollowButton")) {
            if (npc.entityRef == null || !npc.entityRef.isValid()) {
                playerRefComp.sendMessage(Message.translation("general.npc.invalid"));
                return;
            }
            RoutineAIComponent ai = store.getComponent(npc.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
            if (ai == null) {
                playerRefComp.sendMessage(Message.translation("general.npc.invalid"));
                return;
            }

            /* Re-check proximity here rather than trusting the button's visibility: the page may
            have been built before the player walked away. Guards are exempt by design.
            */
            if (npc.profession != Profession.GUARD && !isPlayerNear(store, storeRef)) {
                playerRefComp.sendMessage(Message.translation("ui.follow.unavailable").param("name", npc.name));
                return;
            }

            if (playerRefComp.getUuid().equals(ai.followPlayerId)) {
                RoutineAISystem.stopFollowing(npc.entityRef, ai);
                playerRefComp.sendMessage(Message.translation("ui.follow.stopped").param("name", npc.name));
            } else {
                World world = store.getExternalData().getWorld();
                if (RoutineAISystem.startFollowing(npc.entityRef, npc, ai,
                        playerRefComp.getUuid(), store, world)) {
                    playerRefComp.sendMessage(Message.translation("ui.follow.started").param("name", npc.name));
                } else {
                    playerRefComp.sendMessage(Message.translation("ui.follow.unavailable").param("name", npc.name));
                }
            }
        }
    }

    private void openNpcInventory(Ref<EntityStore> playerRef, Store<EntityStore> store) {
        if (npc.entityRef == null || !npc.entityRef.isValid()) {
            playerRefComp.sendMessage(Message.translation("general.npc.invalid"));
            return;
        }

        InventoryComponent.Storage storage = store.getComponent(npc.entityRef, InventoryComponent.Storage.getComponentType());
        if (storage == null) {
            playerRefComp.sendMessage(Message.translation("general.npc.no_storage"));
            return;
        }

        ItemContainer container = storage.getInventory();
        if (container == null) {
            playerRefComp.sendMessage(Message.translation("general.npc.no_container"));
            return;
        }

        // Sync carried babies to inventory
        BabyCareManager.syncCarriedBabiesToInventory(npc.entityId, container);
        
        // Register inventory change listener to sync baby custody back
        BabyCareManager.registerInventoryListener(npc.entityId, container, playerRefComp.getUuid());

        ContainerWindow window = new ContainerWindow(container);
        player.getPageManager().setPageWithWindows(playerRef, store, Page.Bench, true, window);
    }

    @Override
    public void onDismiss(@Nonnull Ref<EntityStore> playerRef, @Nonnull Store<EntityStore> store) {
        super.onDismiss(playerRef, store);
        OPEN_PAGES.remove(this);

        try {
            if (npc != null && npc.entityRef != null && npc.entityRef.isValid()) {
                NpcFreezeUtil.runWhenSafe(npc.entityRef, () -> {
                    // A newer page may already have taken over this NPC while this cleanup waited.
                    if (!interactionSessionId.equals(npc.uiInteractionSession)
                            || npc.entityRef == null || !npc.entityRef.isValid()) {
                        return;
                    }

                    AnimationUtils.stopAnimation(npc.entityRef, AnimationSlot.Movement, true, store);
                    RoutineAIComponent ai =
                            store.getComponent(npc.entityRef, SimTale.ROUTINE_AI_COMPONENT_TYPE);
                    if (ai != null) {
                        NPCMovementHelper.clearMoveTarget(npc.entityRef, ai);
                        ai.currentTask = RoutineAIComponent.TaskType.IDLE;
                        ai.taskStartTime = 0;
                        ai.targetBlockPosition = null;
                    }
                    releaseMovementAnimation(store);
                    NpcFreezeUtil.unfreeze(store, npc.entityRef);
                    npc.uiInteractionPlayer = null;
                    npc.uiInteractionSession = null;
                    npc.isInteractingViaUI = false;
                });
            }
        } finally {
            resetNpcCamera();
            restorePlayerRotation(playerRef, store);
        }
    }

    /** Refreshes mood displays for open pages; invoked from the NPC tick after mood simulation. */
    public static void refreshOpenPages(SimNPCComponent npc) {
        if (npc == null || OPEN_PAGES.isEmpty()) return;
        Mood mood = npc.getMood();
        for (NPCInteractionPage page : OPEN_PAGES) {
            if (page.npc != npc || page.lastRenderedMood == mood) continue;
            UICommandBuilder update = new UICommandBuilder();
            page.renderMood(update, mood);
            page.sendUpdate(update, false);
        }
    }

    private void renderMood(UICommandBuilder builder, Mood mood) {
        String activeMoodIcon = switch (mood) {
            case HAPPY -> "#MoodHappyIcon";
            case ANGRY -> "#MoodAngryIcon";
            case SAD -> "#MoodSadIcon";
            case SCARED -> "#MoodScaredIcon";
            case SLEEPY -> "#MoodSleepyIcon";
            case EXCITED -> "#MoodExcitedIcon";
            case NEUTRAL -> "#MoodNeutralIcon";
            case BORED -> "#MoodBoredIcon";
        };
        for (String icon : List.of(
                "#MoodHappyIcon", "#MoodNeutralIcon", "#MoodAngryIcon", "#MoodSadIcon",
                "#MoodScaredIcon", "#MoodSleepyIcon", "#MoodExcitedIcon", "#MoodBoredIcon")) {
            builder.set(icon + ".Visible", icon.equals(activeMoodIcon));
        }
        builder.set("#NpcMood.TextSpans", Message.translation("ui.mood." + mood.name().toLowerCase()));
        builder.set("#NpcName.Style.TextColor", switch (mood) {
            case ANGRY -> "#FF6666";
            case SAD -> "#6688CC";
            default -> "#F2E5CE";
        });
        lastRenderedMood = mood;
    }

    private String getParentName(UUID parentId) {
        if (parentId == null) return null;
        for (SimNPCComponent other : SimTale.ACTIVE_NPCS) {
            if (other.entityId != null && other.entityId.equals(parentId)) {
                return other.name;
            }
        }
        for (PlayerRef pRef : Universe.get().getPlayers()) {
            if (pRef.getUuid().equals(parentId)) {
                return pRef.getUsername();
            }
        }
        SimNPCComponent temp = new SimNPCComponent(parentId, "Parent");
        SimNPCPersistence.loadNPC(temp);
        if (!temp.name.equals("Parent")) {
            return temp.name;
        }
        return null;
    }

    /**
     * Fills the four visual slots: profession, favourite, hated, hobby.
     *
     * <p>Each slot hides itself when there is nothing to show, so an unemployed NPC with no known
     * tastes collapses to a hobby alone rather than showing three empty frames.
     */
    private void buildShowcase(UICommandBuilder commandBuilder, SimNPCComponent npc,
            List<String> likes, List<String> hates) {
        /* Captions reuse the keys the rest of the panel already uses for professions and hobbies,
        so a profession renamed in the .lang file changes here too instead of drifting.
        */
        Message professionCaption = npc.profession != null
                ? Message.translation("ui.prof." + npc.profession.name().toLowerCase())
                : null;
        setSlot(commandBuilder, "#SlotProfession",
                NPCShowcaseItems.forProfession(npc.profession), professionCaption);

        /* Row captions come from the same ui.likes/ui.hates keys the old text lines used, so the
        .ui placeholders never end up as the string players actually read.
        */
        commandBuilder.set("#LikesCaption.TextSpans", Message.translation("ui.likes"));
        commandBuilder.set("#HatesCaption.TextSpans", Message.translation("ui.hates"));

        /* Intimacy gate: the player learns a little at first and the rest as the relationship
        deepens. Affinity is the same number the relationship bar already shows, so the panel and
        the unlock progress cannot tell different stories.
        */
        Relationship rel = npc.getRelationship(playerRefComp.getUuid());
        int intimacy = rel != null ? Math.clamp(rel.affinity, 0, 100) : 0;
        setTasteRow(commandBuilder, "#Like", likes, likesUnlocked(intimacy), "#LikesLocked");
        setTasteRow(commandBuilder, "#Hate", hates, hatesUnlocked(intimacy), "#HatesLocked");

        String hobbyItem = npc.preferences != null
                ? NPCShowcaseItems.forHobby(npc.preferences.getHobby()) : null;
        Message hobbyCaption = npc.preferences != null && npc.preferences.getHobby() != null
                ? Message.translation("ui.hobby." + npc.preferences.getHobby().name().toLowerCase())
                : null;
        setSlot(commandBuilder, "#SlotHobby", hobbyItem, hobbyCaption);
    }

    /** Number of taste icons the .ui declares per row; extras beyond this are not shown. */
    private static final int TASTE_SLOTS = 6;

    /**
     * How many taste icons are visible at a given affinity.
     *
     * <p>The early relationship is deliberately stingy — two likes and no hates — and the panel
     * opens up in five steps until everything is visible at 80 affinity.
     */
    private static int likesUnlocked(int intimacy) {
        if (intimacy >= 80) return TASTE_SLOTS;
        if (intimacy >= 60) return 5;
        if (intimacy >= 40) return 4;
        if (intimacy >= 20) return 3;
        return 2;
    }

    private static int hatesUnlocked(int intimacy) {
        if (intimacy >= 80) return TASTE_SLOTS;
        if (intimacy >= 60) return 4;
        if (intimacy >= 40) return 2;
        if (intimacy >= 20) return 1;
        return 0;
    }

    /**
     * Fills one taste row, hiding the icons left over and showing how many remain hidden.
     *
     * <p>The old version showed the entire list. That made an NPC look like it did not hate
     * something it actually hated, but it also handed a stranger the whole personality on the
     * first conversation. The list still never lies about what is visible; the "+N" on the end
     * says there is more to learn.
     */
    private void setTasteRow(UICommandBuilder commandBuilder, String prefix, List<String> items,
            int visibleSlots, String lockedSelector) {
        int available = items != null ? items.size() : 0;
        int shown = Math.min(available, Math.clamp(visibleSlots, 0, TASTE_SLOTS));
        for (int i = 0; i < TASTE_SLOTS; i++) {
            String selector = prefix + i;
            boolean show = i < shown;
            commandBuilder.set(selector + ".Visible", show);
            commandBuilder.set(selector + " #Icon.Visible", show);
            if (show) {
                commandBuilder.set(selector + " #Icon.ItemId", items.get(i));
            }
        }

        int hidden = Math.max(0, available - shown);
        commandBuilder.set(lockedSelector + ".Visible", hidden > 0);
        commandBuilder.set(lockedSelector + ".TextSpans",
                hidden > 0 ? Message.raw("+" + hidden) : Message.raw(""));
    }

    /** Shows one slot, or hides it when the item id is missing. */
    private void setSlot(UICommandBuilder commandBuilder, String selector, String itemId, Message caption) {
        if (itemId == null || itemId.isEmpty()) {
            commandBuilder.set(selector + ".Visible", false);
            return;
        }
        commandBuilder.set(selector + ".Visible", true);
        commandBuilder.set(selector + " #Icon.ItemId", itemId);
        commandBuilder.set(selector + " #Caption.TextSpans",
                caption != null ? caption : Message.raw(""));
    }

    /**
     * Writes the needs line, leading with hunger and colouring it by severity.
     *
     * <p>The thresholds mirror the ones the routine actually acts on, so the label and the
     * behaviour never tell different stories: below 50 the NPC starts looking for food when idle,
     * below 25 it drops whatever it is doing, and below 5 it is losing health.
     */
    private void buildNeedsLine(UICommandBuilder commandBuilder, SimNPCComponent npc) {
        if (npc.entityRef == null) return;

        int hunger = Math.round(NeedsHelper.getNeed(null, npc.entityRef, NeedsHelper.HUNGER_ID));
        int energy = Math.round(NeedsHelper.getNeed(null, npc.entityRef, NeedsHelper.ENERGY_ID));

        Message hungerState;
        String hungerColor;
        /* Same three cuts the routine AI acts on (NeedsHelper.HUNGER_*_THRESHOLD) — they used to
        be repeated here as bare literals, out of sync with the code more than once.
        */
        if (hunger < NeedsHelper.HUNGER_STARVATION_THRESHOLD) {
            hungerState = Message.translation("ui.hunger.starving");
            hungerColor = "#ff4455";
        } else if (hunger < NeedsHelper.HUNGER_INTERRUPT_THRESHOLD) {
            hungerState = Message.translation("ui.hunger.very_hungry");
            hungerColor = "#ff8844";
        } else if (hunger < NeedsHelper.HUNGER_SEEK_FOOD_THRESHOLD) {
            hungerState = Message.translation("ui.hunger.hungry");
            hungerColor = "#ffcc55";
        } else {
            hungerState = Message.translation("ui.hunger.satisfied");
            hungerColor = "#44ff88";
        }


        commandBuilder.set("#NpcHunger.TextSpans", Message.raw(hunger + " / 100"));
        commandBuilder.set("#NpcHunger.Style.TextColor", hungerColor);

        Message energyState;
        String energyColor;
        if (energy < 15) {
            energyState = Message.translation("ui.energy.exhausted");
            energyColor = "#ff4455";
        } else if (energy < 30) {
            energyState = Message.translation("ui.energy.tired");
            energyColor = "#ff8844";
        } else {
            energyState = Message.translation("ui.energy.active");
            energyColor = "#44ff88";
        }

        commandBuilder.set("#NpcEnergy.TextSpans", Message.raw(energy + " / 100"));
        commandBuilder.set("#NpcEnergy.Style.TextColor", energyColor);

        // Use the native Hytale ProgressBar value (0–1) so its fill starts at the left
        // edge of the padded track instead of being laid out as a centered, resized Group.
        commandBuilder.set("#HungerBarFill.Value", Math.clamp(hunger, 0, 100) / 100.0f);
        commandBuilder.set("#EnergyBarFill.Value", Math.clamp(energy, 0, 100) / 100.0f);
    }
}
