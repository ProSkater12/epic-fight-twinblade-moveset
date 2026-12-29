package dev.twinblade.neoforge.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.twinblade.TwinbladeContent;
import dev.twinblade.moveset.TwinbladeAnimations;
import dev.twinblade.skill.TwinbladeFallingSpinSkill;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.client.animation.ClientAnimator;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.api.utils.math.Vec2i;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.gui.EntityUI;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.client.CPSkillRequest;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/** Hold-attack input and remaining-time bar for Falling Spin. */
@Mod(value = TwinbladeContent.MOD_ID, dist = Dist.CLIENT)
public final class FallingSpinClient implements TwinbladeFallingSpinSkill.ClientInput {
    private static final int RESPONSE_TIMEOUT_TICKS = 20;
    /** Outlasts the 8 ticks Epic Fight keeps retrying a blocked attack. */
    private static final int SUPPRESS_AFTER_RELEASE_TICKS = 10;

    private SkillContainer tracked;
    private int heldTicks;
    private boolean claimed;
    private int awaitingResponse;
    private int suppressTicks;

    public FallingSpinClient(IEventBus modBus) {
        TwinbladeFallingSpinSkill.setClientInput(this);
        modBus.addListener(this::registerGui);
    }

    private void registerGui(RegisterGuiLayersEvent event) {
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(TwinbladeContent.MOD_ID, "falling_spin_bar"),
                FallingSpinClient::renderBar
        );
    }

    private static boolean attackHeld() {
        return Minecraft.getInstance().screen == null && InputManager.isActionActive(EpicFightInputAction.ATTACK);
    }

    @Override
    public void tick(TwinbladeFallingSpinSkill skill, SkillContainer container) {
        if (tracked != container) {
            tracked = container;
            heldTicks = 0;
            claimed = false;
            awaitingResponse = 0;
            suppressTicks = 0;
        }
        boolean held = attackHeld();
        if (container.isActivated() || awaitingResponse > 0) {
            awaitingResponse = container.isActivated() ? 0 : awaitingResponse - 1;
        }
        if (suppressTicks > 0) {
            suppressTicks--;
        }

        boolean landed = TwinbladeFallingSpinSkill.hasLanded(container.getExecutor().getOriginal());
        if ((landed || !held) && (container.isActivated() || awaitingResponse > 0)) {
            EpicFightNetworkManager.sendToServer(
                    new CPSkillRequest(container.getSlot(), CPSkillRequest.WorkType.CANCEL));
            container.deactivate();
            awaitingResponse = 0;
            stop(container);
        }

        if (!held) {
            if (claimed) {
                suppressTicks = SUPPRESS_AFTER_RELEASE_TICKS;
            }
            heldTicks = 0;
            claimed = false;
        } else if (!claimed) {
            if (skill.canStart(container)) {
                if (++heldTicks > ClientConfig.holdingThreshold) {
                    claimed = true;
                    awaitingResponse = RESPONSE_TIMEOUT_TICKS;
                    EpicFightNetworkManager.sendToServer(new CPSkillRequest(
                            container.getSlot(),
                            CPSkillRequest.WorkType.CAST,
                            TwinbladeFallingSpinSkill.castArguments()
                    ));
                }
            } else {
                heldTicks = 0;
            }
        }
    }

    @Override
    public void stop(SkillContainer container) {
        ClientAnimator animator = container.getExecutor().getClientAnimator();
        AnimationPlayer player = animator.baseLayer.animationPlayer;
        if (player.getRealAnimation().equals(TwinbladeAnimations.FALLING_SPIN)) {
            if (player.getAnimation().get().isLinkAnimation()) {
                // Replacing the blend-in discards the spin queued behind it.
                animator.baseLayer.playAnimationInstantly(TwinbladeAnimations.FALLING_SPIN, container.getExecutor());
            }
            if (!player.isEnd()) {
                player.terminate(container.getExecutor());
            }
        }
        ControlEngine.getInstance().unlockHotkeys();
    }

    @Override
    public boolean blocksAttack(TwinbladeFallingSpinSkill skill, SkillContainer container) {
        // Epic Fight reads input before the player tick, so on release `claimed` is still set.
        if (tracked == container && (claimed || suppressTicks > 0)) {
            return true;
        }
        // With a separate weapon skill key, attacks fire on press, before a hold can be detected.
        boolean firesOnPress = !InputManager.isBoundToSamePhysicalInput(
                EpicFightInputAction.ATTACK, EpicFightInputAction.WEAPON_INNATE_SKILL);
        return firesOnPress && attackHeld() && skill.canStart(container);
    }

    private static void renderBar(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayerPatch player = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (minecraft.options.hideGui || player == null || !player.getOriginal().isAlive()) {
            return;
        }
        SkillContainer container = player.getSkill(SkillSlots.MOVER);
        if (!(container.getSkill() instanceof TwinbladeFallingSpinSkill skill) || !container.isActivated()) {
            return;
        }
        // Same texture, size and position as Epic Fight's charging bar (Steel Whirlwind).
        float ratio = Math.max(0.0F, Math.min(1.0F,
                container.getDurationRatio(deltaTracker.getGameTimeDeltaPartialTick(false))));
        Vec2i pos = ClientConfig.getChargingBarPosition();
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        graphics.blit(EntityUI.BATTLE_ICON, pos.x, pos.y, 1, 71, 238, 13, 255, 255);
        graphics.blit(EntityUI.BATTLE_ICON, pos.x, pos.y, 1, 57, (int) (238 * ratio), 13, 255, 255);

        Font font = minecraft.font;
        Component name = skill.getDisplayName();
        graphics.drawString(font, name, pos.x + 120 - font.width(name) / 2, pos.y - 12, 0xFFFFFF, true);
    }
}
