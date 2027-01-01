package meknuc.machine;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.common.CommonWorldTickHandler;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.prefab.TileEntityConfigurableMachine;
import mekanism.common.tile.prefab.TileEntityRecipeMachine;
import mekanism.common.util.EnumUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class MeknucProgressMachine<RECIPE extends MekanismRecipe<?>> extends TileEntityConfigurableMachine {

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_RECIPE = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_ENERGY = 4;

    private final List<CachedRecipe.OperationTracker.RecipeError> errorTypes;
    private final boolean[] trackedErrors;
    protected final BooleanSupplier recheckAllRecipeErrors;
    protected RecipeCacheMonitor recipeCacheLookupMonitor;
    protected long clientEnergyUsed;
    private int operatingTicks;
    protected int baseTicksRequired;
    public int ticksRequired;
    private int operationsPerTick = 1;
    private int status = STATUS_IDLE;

    protected MeknucProgressMachine(Holder<Block> blockProvider, BlockPos pos, BlockState state,
          List<CachedRecipe.OperationTracker.RecipeError> errorTypes, int baseTicksRequired) {
        super(blockProvider, pos, state);
        this.errorTypes = List.copyOf(errorTypes);
        this.trackedErrors = new boolean[this.errorTypes.size()];
        this.recheckAllRecipeErrors = TileEntityRecipeMachine.shouldRecheckAllErrors(this);
        this.baseTicksRequired = Math.max(1, baseTicksRequired);
        this.ticksRequired = this.baseTicksRequired;
        this.operationsPerTick = MekanismUtils.getOperationsPerTick(this, this.baseTicksRequired, 1);
        ConfigInfo energy = configComponent.getConfig(TransmissionType.ENERGY);
        if (energy != null) {
            for (RelativeSide side : EnumUtils.SIDES) {
                energy.setDataType(DataType.INPUT, side);
            }
        }
    }

    @Override
    protected void presetVariables() {
        super.presetVariables();
        recipeCacheLookupMonitor = new RecipeCacheMonitor();
    }

    @Nullable
    protected abstract RECIPE findRecipe();

    @NotNull
    protected abstract CachedRecipe<RECIPE> createNewCachedRecipe(@NotNull RECIPE recipe);

    public abstract MachineEnergyContainer<?> getEnergyContainer();

    protected boolean hasInputForRecipe() {
        return false;
    }

    protected long processRecipe() {
        long usedEnergy = recipeCacheLookupMonitor.updateAndProcess(getEnergyContainer());
        status = computeStatus();
        return usedEnergy;
    }

    private int computeStatus() {
        if (hasError(CachedRecipe.OperationTracker.RecipeError.NOT_ENOUGH_ENERGY)
              || hasError(CachedRecipe.OperationTracker.RecipeError.NOT_ENOUGH_ENERGY_REDUCED_RATE)) {
            return STATUS_NO_ENERGY;
        }
        if (hasError(CachedRecipe.OperationTracker.RecipeError.NOT_ENOUGH_OUTPUT_SPACE)) {
            return STATUS_OUTPUT_FULL;
        }
        if (hasError(CachedRecipe.OperationTracker.RecipeError.NOT_ENOUGH_INPUT)
              || hasError(CachedRecipe.OperationTracker.RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT)) {
            return STATUS_NO_RECIPE;
        }
        if (getActive()) {
            return STATUS_RUNNING;
        }
        return recipeCacheLookupMonitor.hasNoRecipe() && hasInputForRecipe() ? STATUS_NO_RECIPE : STATUS_IDLE;
    }

    protected boolean hasError(CachedRecipe.OperationTracker.RecipeError error) {
        int index = errorTypes.indexOf(error);
        return index != -1 && trackedErrors[index];
    }

    protected void setBaseTicksRequired(int ticks) {
        this.baseTicksRequired = Math.max(1, ticks);
        recalculateTicks();
    }

    private void recalculateTicks() {
        this.ticksRequired = MekanismUtils.getTicks(this, baseTicksRequired);
        this.operationsPerTick = MekanismUtils.getOperationsPerTick(this, baseTicksRequired, 1);
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade == Upgrade.SPEED) {
            recalculateTicks();
        }
    }

    protected void onErrorsChanged(Set<CachedRecipe.OperationTracker.RecipeError> errors) {
        for (int i = 0; i < trackedErrors.length; i++) {
            trackedErrors[i] = errors.contains(errorTypes.get(i));
        }
    }

    protected void clearRecipeErrors() {
        Arrays.fill(trackedErrors, false);
    }

    public BooleanSupplier getWarningCheck(CachedRecipe.OperationTracker.RecipeError error) {
        int index = errorTypes.indexOf(error);
        return index == -1 ? () -> false : () -> trackedErrors[index];
    }

    protected int getSavedOperatingTicks() {
        return getOperatingTicks();
    }

    public int getOperatingTicks() {
        return operatingTicks;
    }

    protected void setOperatingTicks(int ticks) {
        this.operatingTicks = Math.max(0, ticks);
    }

    public int getTicksRequired() {
        return ticksRequired;
    }

    public int getOperationsPerTick() {
        return operationsPerTick;
    }

    public double getScaledProgress() {
        return ticksRequired <= 0 ? 0.0D : (double) getOperatingTicks() / ticksRequired;
    }

    public int getProgressPercent() {
        return ticksRequired <= 0 ? 0 : Math.min(100, (int) (getOperatingTicks() * 100L / ticksRequired));
    }

    public int getStatus() {
        return status;
    }

    public long getEnergyUsed() {
        return clientEnergyUsed;
    }

    @Nullable
    protected String getLegacyProgressKey() {
        return null;
    }

    @NotNull
    @Override
    public List<Component> getInfo(@NotNull Upgrade upgrade) {
        return UpgradeUtils.getMultScaledInfo(this, upgrade);
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag nbt, @NotNull HolderLookup.Provider provider) {
        super.saveAdditional(nbt, provider);
        nbt.putInt("progress", getOperatingTicks());
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag nbt, @NotNull HolderLookup.Provider provider) {
        super.loadAdditional(nbt, provider);
        setOperatingTicks(nbt.getInt("progress"));
        if (getOperatingTicks() <= 0) {
            String legacyKey = getLegacyProgressKey();
            if (legacyKey != null) {
                setOperatingTicks(nbt.getInt(legacyKey));
            }
        }
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.trackArray(trackedErrors);
        container.track(SyncableInt.create(this::getOperatingTicks, this::setOperatingTicks));
        container.track(SyncableInt.create(this::getTicksRequired, value -> ticksRequired = Math.max(1, value)));
        container.track(SyncableInt.create(this::getStatus, value -> status = value));
        container.track(SyncableLong.create(this::getEnergyUsed, value -> clientEnergyUsed = value));
    }

    protected class RecipeCacheMonitor implements IContentsListener {

        private CachedRecipe<RECIPE> cachedRecipe;
        private boolean hasNoRecipe;
        private boolean shouldUnpause;

        @Override
        public void onContentsChanged() {
            MeknucProgressMachine.this.onContentsChanged();
            onChange();
        }

        public void onChange() {
            hasNoRecipe = false;
            shouldUnpause = true;
        }

        public boolean hasNoRecipe() {
            return hasNoRecipe;
        }

        public long updateAndProcess(IEnergyContainer container) {
            long prev = container.getEnergy();
            return updateAndProcess() ? Math.max(0L, prev - container.getEnergy()) : 0L;
        }

        public boolean updateAndProcess() {
            CachedRecipe<RECIPE> oldCache = cachedRecipe;
            cachedRecipe = getUpdatedCache();
            if (cachedRecipe != oldCache) {
                clearRecipeErrors();
            }
            if (cachedRecipe != null) {
                if (shouldUnpause) {
                    shouldUnpause = false;
                    cachedRecipe.unpauseErrors();
                }
                cachedRecipe.process();
                return true;
            }
            return false;
        }

        @Nullable
        private CachedRecipe<RECIPE> getUpdatedCache() {
            boolean cacheInvalid = CommonWorldTickHandler.flushTagAndRecipeCaches;
            CachedRecipe<RECIPE> currentCache = cacheInvalid ? null : cachedRecipe;
            if ((currentCache == null || !currentCache.isInputValid()) && (cacheInvalid || !hasNoRecipe)) {
                RECIPE recipe = findRecipe();
                if (recipe == null) {
                    hasNoRecipe = true;
                } else {
                    CachedRecipe<RECIPE> cached = createNewCachedRecipe(recipe);
                    if (currentCache == null || cached != null) {
                        if (currentCache == null) {
                            cached.loadSavedOperatingTicks(getSavedOperatingTicks());
                        }
                        return cached;
                    }
                }
            }
            return currentCache;
        }
    }
}
