package dev.twinblade.skill;

import dev.twinblade.moveset.TwinbladeAnimations;
import dev.twinblade.weapon.TwinbladeWeaponCategories;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.event.EntityEventListener;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.client.gui.BattleModeGui;
import yesman.epicfight.network.EpicFightNetworkManager;
import yesman.epicfight.network.server.SPSkillFeedback;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillBuilder;
import yesman.epicfight.skill.SkillCategories;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Prototype mover skill: overhead spin with Slow Falling while the attack button
 * is held in a fall. Epic Fight's mobility key is ignored; only cast requests
 * carrying {@link #castArguments()} start it.
 */
public final class TwinbladeFallingSpinSkill extends Skill {
    private static final String HOLD_ATTACK_ARG = "twinblade_hold_attack";

    /** Client input handling, installed by the loader on the physical client. */
    public interface ClientInput {
        void tick(TwinbladeFallingSpinSkill skill, SkillContainer container);

        boolean blocksAttack(TwinbladeFallingSpinSkill skill, SkillContainer container);

        /** Stops the local animation and unlocks weapon switching. */
        void stop(SkillContainer container);
    }

    private static ClientInput clientInput;

    public static void setClientInput(ClientInput input) {
        clientInput = input;
    }

    public static SkillBuilder<?> createFallingSpinBuilder() {
        return Skill.createMoverBuilder(TwinbladeFallingSpinSkill::new)
                .setActivateType(ActivateType.DURATION)
                .setResource(Resource.COOLDOWN);
    }

    public static CompoundTag castArguments() {
        CompoundTag args = new CompoundTag();
        args.putBoolean(HOLD_ATTACK_ARG, true);
        return args;
    }

    public TwinbladeFallingSpinSkill(SkillBuilder<?> builder) {
        super(builder);
        this.consumption = FallingSpinRules.COOLDOWN_SECONDS;
        this.maxDuration = FallingSpinRules.MAX_DURATION_TICKS;
        this.maxStackSize = 1;
    }

    @Override
    public void onInitiate(SkillContainer container, EntityEventListener eventListener) {
        super.onInitiate(container, eventListener);
        PlayerPatch<?> player = container.getExecutor();

        eventListener.registerEvent(EpicFightEventHooks.Player.CAST_SKILL, event -> {
            Skill cast = event.getSkillContainer().getSkill();
            if (cast == this) {
                CompoundTag args = event.getArguments();
                event.setSkillExecutable(args != null && args.getBoolean(HOLD_ATTACK_ARG) && isReady(container));
            } else if (cast != null && cast.getCategory() == SkillCategories.BASIC_ATTACK) {
                boolean block = container.isActivated()
                        || (player.isLogicalClient() && clientInput != null && clientInput.blocksAttack(this, container));
                if (block) {
                    event.cancel();
                }
            }
        }, this);
    }

    /**
     * Epic Fight spends the cooldown charge on activation and normally starts
     * recharging at once. Hold it until the skill ends, so there are always
     * 5 seconds between uses.
     */
    @Override
    public float getCooldownRegenPerSecond(PlayerPatch<?> executor) {
        boolean active = executor.getSkillContainerFor(this).map(SkillContainer::isActivated).orElse(false);
        return FallingSpinRules.cooldownRate(active, super.getCooldownRegenPerSecond(executor));
    }

    @Override
    public boolean shouldDraw(SkillContainer container) {
        return !container.isActivated() && container.getStack() == 0
                && !container.getExecutor().getOriginal().isCreative();
    }

    @Override
    public void drawOnGui(BattleModeGui gui, SkillContainer container, GuiGraphics guiGraphics,
                          float x, float y, float partialTick) {
        guiGraphics.blit(getSkillTexture(), (int) x, (int) y, 24, 24, 0, 0, 1, 1, 1, 1);
        String remaining = String.valueOf((int) Math.ceil(container.getNeededResource()));
        guiGraphics.drawString(gui.getFont(), remaining, x + 12 - 4 * remaining.length(), y + 6, 0xFFFFFF, true);
    }

    /** Rejects the mobility key; the CAST_SKILL listener admits hold-attack requests. */
    @Override
    public boolean canExecute(SkillContainer container) {
        return false;
    }

    @Override
    public boolean isExecutableState(PlayerPatch<?> executor) {
        Player player = executor.getOriginal();
        return executor.isEpicFightMode()
                && !player.isSpectator()
                && !hasLanded(player)
                && player.fallDistance > 0.0F
                && !executor.isHoldingAny()
                && executor.getEntityState().canUseSkill();
    }

    private boolean isReady(SkillContainer container) {
        return !container.isActivated() && !container.isDisabled() && holdsTwinblade(container.getExecutor());
    }

    /** Side-effect-free check used by client input. */
    public boolean canStart(SkillContainer container) {
        PlayerPatch<?> executor = container.getExecutor();
        return isReady(container)
                && isExecutableState(executor)
                && (executor.getOriginal().isCreative() || container.getStack() >= 1);
    }

    private static boolean holdsTwinblade(PlayerPatch<?> executor) {
        return executor.getPrimaryItemCapability().getWeaponCategory() == TwinbladeWeaponCategories.TWINBLADE;
    }

    public static boolean hasLanded(Player player) {
        return FallingSpinRules.hasLanded(
                player.onGround(),
                player.isInWater() || player.isInLava(),
                player.onClimbable(),
                player.isPassenger(),
                player.isFallFlying(),
                player.getAbilities().flying);
    }

    @Override
    public void executeOnServer(SkillContainer container, CompoundTag args) {
        ServerPlayerPatch executor = container.getServerExecutor();
        container.activate();
        applySlowFalling(executor.getOriginal());
        // Activation reaches the client before the animation, so the loop is never seen as orphaned.
        EpicFightNetworkManager.sendToPlayer(SPSkillFeedback.executed(container.getSlot()), executor.getOriginal());
        executor.playAnimationSynchronized(TwinbladeAnimations.FALLING_SPIN, 0.0F);
    }

    @Override
    public void executeOnClient(SkillContainer container, CompoundTag args) {
        container.activate();
    }

    @Override
    public void cancelOnServer(SkillContainer container, CompoundTag args) {
        if (!container.isActivated()) {
            return;
        }
        // Deactivating also lets the cooldown start refilling.
        container.deactivate();
        cleanUp(container.getServerExecutor());
        super.cancelOnServer(container, args);
    }

    @Override
    public void cancelOnClient(SkillContainer container, CompoundTag args) {
        container.deactivate();
        if (clientInput != null) {
            clientInput.stop(container);
        }
        super.cancelOnClient(container, args);
    }

    @Override
    public void onRemoved(SkillContainer container) {
        if (container.isActivated()) {
            container.runOnServer(TwinbladeFallingSpinSkill::cleanUp);
        }
        super.onRemoved(container);
    }

    @Override
    public void updateContainer(SkillContainer container) {
        super.updateContainer(container);
        if (container.getExecutor().isLogicalClient()) {
            if (clientInput != null) {
                clientInput.tick(this, container);
            }
            return;
        }
        ServerPlayerPatch executor = container.getServerExecutor();
        boolean spinning = executor.getAnimator().getPlayer(TwinbladeAnimations.FALLING_SPIN)
                .filter(animation -> !animation.isEnd())
                .isPresent();
        if (!container.isActivated()) {
            if (spinning) {
                cleanUp(executor);
            }
            return;
        }
        Player player = executor.getOriginal();
        if (hasLanded(player) || !spinning || !holdsTwinblade(executor) || !executor.isEpicFightMode()) {
            cancelOnServer(container, null);
        } else if (FallingSpinRules.shouldRefreshSlowFalling(this.maxDuration, container.getRemainDuration())) {
            applySlowFalling(player);
        }
    }

    private static void applySlowFalling(Player player) {
        player.addEffect(new MobEffectInstance(
                MobEffects.SLOW_FALLING, FallingSpinRules.SLOW_FALLING_TICKS, 0, false, false, true));
    }

    private static void cleanUp(ServerPlayerPatch executor) {
        executor.getOriginal().removeEffect(MobEffects.SLOW_FALLING);
        if (executor.getAnimator().isPlaying(TwinbladeAnimations.FALLING_SPIN)) {
            // Drop the animation queued behind the blend-in.
            executor.getAnimator().reserveAnimation(null);
        }
        executor.stopPlaying(TwinbladeAnimations.FALLING_SPIN);
    }
}
