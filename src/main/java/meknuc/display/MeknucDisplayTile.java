package meknuc.display;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import mekanism.api.Upgrade;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.common.block.attribute.Attribute;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.util.WorldUtils;
import meknuc.machine.MeknucProgressMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class MeknucDisplayTile extends TileEntityMekanism {

    public static final int MAX_PANEL_SIZE = 9;

    private static final int UPDATE_INTERVAL = 20;
    private static final String TAG_LINES = "displayLines";
    private static final String TAG_MASTER = "displayMaster";
    private static final String TAG_WIDTH = "displayWidth";
    private static final String TAG_HEIGHT = "displayHeight";

    private List<String> lines = List.of();
    private boolean master;
    private int panelWidth = 1;
    private int panelHeight = 1;
    private int updateTimer;

    public MeknucDisplayTile(BlockPos pos, BlockState state) {
        super(MeknucDisplayBlocks.DISPLAY_SCREEN, pos, state);
    }

    @Override
    protected boolean onUpdateServer() {
        if (--updateTimer > 0) {
            return false;
        }
        updateTimer = UPDATE_INTERVAL;
        return rebuild();
    }

    @Override
    public void onNeighborChange(Block block, BlockPos neighborPos) {
        super.onNeighborChange(block, neighborPos);
        updateTimer = 0;
    }

    private boolean rebuild() {
        Direction facing = Attribute.getFacing(getBlockState());
        if (facing == null) {
            return clear();
        }
        int offsetX = facing.getAxis() == Direction.Axis.Z ? 1 : 0;
        int offsetZ = facing.getAxis() == Direction.Axis.X ? 1 : 0;
        BlockPos corner = findCorner(facing, offsetX, offsetZ);
        int width = measure(corner, facing, offsetX, offsetZ, 0);
        int height = measure(corner, facing, 0, 1, 1);
        if (!isFullRectangle(corner, facing, offsetX, offsetZ, width, height)) {
            width = 1;
            height = 1;
        }
        boolean newMaster = corner.equals(worldPosition);
        int newWidth = newMaster ? width : 1;
        int newHeight = newMaster ? height : 1;
        List<String> newLines = newMaster ? buildLines(corner, width, height, offsetX, offsetZ) : List.of();
        if (newMaster == master && newWidth == panelWidth && newHeight == panelHeight && newLines.equals(lines)) {
            return false;
        }
        master = newMaster;
        panelWidth = newWidth;
        panelHeight = newHeight;
        lines = newLines;
        setChanged();
        return true;
    }

    private boolean clear() {
        if (!master && lines.isEmpty()) {
            return false;
        }
        master = false;
        panelWidth = 1;
        panelHeight = 1;
        lines = List.of();
        setChanged();
        return true;
    }

    private BlockPos findCorner(Direction facing, int offsetX, int offsetZ) {
        BlockPos corner = worldPosition;
        for (int i = 1; i < MAX_PANEL_SIZE; i++) {
            BlockPos previous = corner.offset(-offsetX, 0, -offsetZ);
            if (!isScreen(previous, facing)) {
                break;
            }
            corner = previous;
        }
        for (int i = 1; i < MAX_PANEL_SIZE; i++) {
            BlockPos previous = corner.offset(0, -1, 0);
            if (!isScreen(previous, facing)) {
                break;
            }
            corner = previous;
        }
        return corner;
    }

    private int measure(BlockPos corner, Direction facing, int offsetX, int offsetZ, int offsetY) {
        int size = 1;
        while (size < MAX_PANEL_SIZE && isScreen(corner.offset(offsetX * size, offsetY * size, offsetZ * size), facing)) {
            size++;
        }
        return size;
    }

    private boolean isFullRectangle(BlockPos corner, Direction facing, int offsetX, int offsetZ, int width, int height) {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (!isScreen(corner.offset(offsetX * x, y, offsetZ * x), facing)) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean isScreen(BlockPos pos, Direction facing) {
        if (level == null || !WorldUtils.isBlockLoaded(level, pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        return state.is(MeknucDisplayBlocks.DISPLAY_SCREEN.get()) && Attribute.getFacing(state) == facing;
    }

    private List<String> buildLines(BlockPos corner, int width, int height, int offsetX, int offsetZ) {
        if (level == null) {
            return List.of();
        }
        List<TileEntityMekanism> machines = new ArrayList<>();
        for (int i = 0; i < width; i++) {
            BlockPos machinePos = corner.offset(offsetX * i, -1, offsetZ * i);
            TileEntityMekanism machine = WorldUtils.getTileEntity(TileEntityMekanism.class, level, machinePos);
            if (machine != null) {
                machines.add(machine);
            }
        }
        int rows = MeknucDisplayLayout.rows(height);
        int columns = MeknucDisplayLayout.columns(width);
        List<String> result = new ArrayList<>();
        if (machines.isEmpty()) {
            result.add(fit("NO MACHINE", columns));
            return result;
        }
        int sectionRows = Math.max(1, rows / machines.size());
        for (TileEntityMekanism machine : machines) {
            result.addAll(buildSection(machine, sectionRows, columns));
            if (result.size() >= rows) {
                break;
            }
        }
        return List.copyOf(result.subList(0, Math.min(result.size(), rows)));
    }

    private List<String> buildSection(TileEntityMekanism machine, int budget, int columns) {
        List<String> section = new ArrayList<>();
        section.add(fit(machine.getBlockState().getBlock().getName().getString(), columns));
        if (section.size() >= budget) {
            return section;
        }
        if (machine instanceof MeknucProgressMachine<?> progress) {
            section.add(fit(statusText(progress.getStatus()), columns));
            if (section.size() < budget) {
                section.add(progressBar(progress.getProgressPercent(), columns));
            }
        } else {
            section.add(machine.getActive() ? "ACTIVE" : "IDLE");
        }
        if (section.size() < budget) {
            String energy = energyLine(machine, columns);
            if (energy != null) {
                section.add(energy);
            }
        }
        if (section.size() < budget) {
            String upgrades = upgradeLine(machine);
            if (upgrades != null) {
                section.add(upgrades);
            }
        }
        for (IChemicalTank tank : machine.getChemicalTanks(null)) {
            if (section.size() >= budget) {
                break;
            }
            if (tank.isEmpty()) {
                continue;
            }
            ChemicalStack stack = tank.getStack();
            section.add(fit(stack.getTextComponent().getString() + " " + format(stack.getAmount()) + "/"
                  + format(tank.getCapacity()), columns));
        }
        for (IExtendedFluidTank tank : machine.getFluidTanks(null)) {
            if (section.size() >= budget) {
                break;
            }
            if (tank.isEmpty()) {
                continue;
            }
            section.add(fit(tank.getFluid().getHoverName().getString() + " " + format(tank.getFluidAmount()) + "/"
                  + format(tank.getCapacity()), columns));
        }
        return section;
    }

    private String energyLine(TileEntityMekanism machine, int columns) {
        long stored = 0L;
        long capacity = 0L;
        for (IEnergyContainer container : machine.getEnergyContainers(null)) {
            stored = Math.min(Long.MAX_VALUE / 4, stored + container.getEnergy());
            capacity = Math.min(Long.MAX_VALUE / 4, capacity + container.getMaxEnergy());
        }
        if (capacity <= 0L) {
            return null;
        }
        int percent = (int) Math.min(100L, stored * 100L / capacity);
        return fit("E " + format(stored) + "/" + format(capacity) + " " + percent + "%", columns);
    }

    private String upgradeLine(TileEntityMekanism machine) {
        if (!machine.supportsUpgrades() || machine.getComponent() == null) {
            return null;
        }
        int total = 0;
        for (Upgrade upgrade : machine.getComponent().getInstalledTypes()) {
            total += machine.getComponent().getUpgrades(upgrade);
        }
        return "UP " + total;
    }

    private String progressBar(int percent, int columns) {
        int clamped = Mth.clamp(percent, 0, 100);
        int barWidth = Math.max(1, columns - 7);
        int filled = Mth.clamp(clamped * barWidth / 100, 0, barWidth);
        StringBuilder builder = new StringBuilder(barWidth + 7);
        builder.append('[');
        for (int i = 0; i < barWidth; i++) {
            builder.append(i < filled ? '#' : '-');
        }
        builder.append("] ").append(clamped).append('%');
        return builder.toString();
    }

    private static String statusText(int status) {
        return switch (status) {
            case MeknucProgressMachine.STATUS_RUNNING -> "RUNNING";
            case MeknucProgressMachine.STATUS_NO_RECIPE -> "NO RECIPE";
            case MeknucProgressMachine.STATUS_OUTPUT_FULL -> "OUTPUT FULL";
            case MeknucProgressMachine.STATUS_NO_ENERGY -> "NO ENERGY";
            default -> "IDLE";
        };
    }

    private static String fit(String text, int columns) {
        int limit = Math.max(1, columns);
        return text.length() <= limit ? text : text.substring(0, limit);
    }

    private static String format(long value) {
        if (value >= 1_000_000_000L) {
            return String.format(Locale.ROOT, "%.1fG", value / 1_000_000_000.0D);
        }
        if (value >= 1_000_000L) {
            return String.format(Locale.ROOT, "%.1fM", value / 1_000_000.0D);
        }
        if (value >= 1_000L) {
            return String.format(Locale.ROOT, "%.1fk", value / 1_000.0D);
        }
        return Long.toString(value);
    }

    public List<String> getLines() {
        return lines;
    }

    public boolean isMaster() {
        return master;
    }

    public int getPanelWidth() {
        return panelWidth;
    }

    public int getPanelHeight() {
        return panelHeight;
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag nbt, @NotNull HolderLookup.Provider provider) {
        super.saveAdditional(nbt, provider);
        writeDisplay(nbt);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag nbt, @NotNull HolderLookup.Provider provider) {
        super.loadAdditional(nbt, provider);
        readDisplay(nbt);
    }

    @NotNull
    @Override
    public CompoundTag getReducedUpdateTag(@NotNull HolderLookup.Provider provider) {
        CompoundTag tag = super.getReducedUpdateTag(provider);
        writeDisplay(tag);
        return tag;
    }

    @Override
    public void handleUpdateTag(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.handleUpdateTag(tag, provider);
        readDisplay(tag);
    }

    private void writeDisplay(CompoundTag tag) {
        ListTag list = new ListTag();
        for (String line : lines) {
            list.add(StringTag.valueOf(line));
        }
        tag.put(TAG_LINES, list);
        tag.putBoolean(TAG_MASTER, master);
        tag.putInt(TAG_WIDTH, panelWidth);
        tag.putInt(TAG_HEIGHT, panelHeight);
    }

    private void readDisplay(CompoundTag tag) {
        List<String> read = new ArrayList<>();
        ListTag list = tag.getList(TAG_LINES, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            read.add(list.getString(i));
        }
        lines = List.copyOf(read);
        master = tag.getBoolean(TAG_MASTER);
        panelWidth = Math.max(1, tag.getInt(TAG_WIDTH));
        panelHeight = Math.max(1, tag.getInt(TAG_HEIGHT));
    }
}
