package com.jspids.block;

import com.jspids.JspidsBlockEntities;
import com.jspids.compat.AutoSwitchData;
import com.jspids.packet.JspidsPacketServer;
import mtr.block.IBlock;
import mtr.data.IPIDS;
import mtr.mappings.BlockDirectionalMapper;
import mtr.mappings.BlockEntityMapper;
import mtr.mappings.EntityBlockMapper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Standalone single-block PIDS Projector ({@code jspids:pids_projector}).
 * Does NOT extend YJCM's {@code JobanPIDSBase} so it carries zero dependency on {@code com.jsblock.*}.
 */
public class PIDSProjectorBlock extends BlockDirectionalMapper implements EntityBlockMapper, IPIDS {

    public static final float PROJECTOR_PANEL_SCALE = 1.26315F;

    public PIDSProjectorBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GRAY)
                .requiresCorrectToolForDrops()
                .strength(2)
                .lightLevel(state -> 5)
                .noOcclusion()
                .isViewBlocking((state, world, pos) -> false)
                .isSuffocating((state, world, pos) -> false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockEntityMapper createBlockEntity(BlockPos pos, BlockState state) {
        return new PIDSProjectorBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
    }

    @Override
    public void setPlacedBy(Level world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack itemStack) {
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState newState, LevelAccessor world, BlockPos pos, BlockPos posFrom) {
        return state;
    }

    @Override
    public InteractionResult use(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return IBlock.checkHoldingBrush(world, player, () -> {
            final BlockEntity entity = world.getBlockEntity(pos);
            if (entity instanceof PIDSProjectorBlockEntity projector && player instanceof ServerPlayer serverPlayer) {
                projector.syncData();
                final int max = projector.getMaxArrivals();
                final String[] messages = new String[max];
                final boolean[] rowHidden = new boolean[max];
                for (int i = 0; i < max; i++) {
                    messages[i] = projector.getMessage(i);
                    rowHidden[i] = projector.getHideArrival(i);
                }
                JspidsPacketServer.sendPidsProjectorScreenS2C(
                        serverPlayer, pos, projector.getPresetID(),
                        messages, rowHidden, projector.getHidePlatformNumber(),
                        projector.getPlatformIds(),
                        projector.getOffsetX(), projector.getOffsetY(), projector.getOffsetZ(),
                        projector.getRotateX(), projector.getRotateY(), projector.getRotateZ(),
                        projector.getScale(),
                        projector.getAutoSwitch());
            }
        });
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    public static class PIDSProjectorBlockEntity extends IPIDS.TileEntityPIDS {
        public static final int MAX_ARRIVALS = 4;

        private static final String KEY_SCREEN_ID = "screen_id";
        private static final String KEY_HIDE_PLATFORM_NUMBER = "hide_platform_number";
        private static final String KEY_OFFSET_X = "offset_x";
        private static final String KEY_OFFSET_Y = "offset_y";
        private static final String KEY_OFFSET_Z = "offset_z";
        private static final String KEY_ROTATE_X = "rotate_x";
        private static final String KEY_ROTATE_Y = "rotate_y";
        private static final String KEY_ROTATE_Z = "rotate_z";
        private static final String KEY_SCALE = "scale";
        private static final String KEY_AUTO_SWITCH_ENABLED = "auto_switch_enabled";
        private static final String KEY_AUTO_SWITCH_PRESET = "auto_switch_preset";
        private static final String KEY_AUTO_SWITCH_COUNTDOWN = "auto_switch_countdown";
        private static final String KEY_AUTO_SWITCH_DURATION = "auto_switch_duration";
        private static final String KEY_DEP_AUTO_SWITCH_ENABLED = "dep_auto_switch_enabled";
        private static final String KEY_DEP_AUTO_SWITCH_PRESET = "dep_auto_switch_preset";
        private static final String KEY_DEP_AUTO_SWITCH_COUNTDOWN = "dep_auto_switch_countdown";
        private static final String KEY_DEP_AUTO_SWITCH_DURATION = "dep_auto_switch_duration";
        private static final String KEY_DEP_AUTO_SWITCH_UNTIL_CLOSE = "dep_auto_switch_until_close";

        private String presetID = "";
        private boolean hidePlatformNumber = false;
        private double offsetX = 0;
        private double offsetY = 0;
        private double offsetZ = 0;
        private double rotateX = 0;
        private double rotateY = 0;
        private double rotateZ = 0;
        private double scale = 1;
        private AutoSwitchData autoSwitch = AutoSwitchData.EMPTY;

        public PIDSProjectorBlockEntity(BlockPos pos, BlockState state) {
            super(JspidsBlockEntities.PIDS_PROJECTOR_TILE_ENTITY.get(), pos, state);
        }

        @Override
        public void readCompoundTag(CompoundTag tag) {
            super.readCompoundTag(tag);
            presetID = tag.getString(KEY_SCREEN_ID);
            hidePlatformNumber = tag.getBoolean(KEY_HIDE_PLATFORM_NUMBER);
            offsetX = tag.contains("x1") ? tag.getDouble("x1") : tag.getDouble(KEY_OFFSET_X);
            offsetY = tag.contains("y1") ? tag.getDouble("y1") : tag.getDouble(KEY_OFFSET_Y);
            offsetZ = tag.contains("z1") ? tag.getDouble("z1") : tag.getDouble(KEY_OFFSET_Z);
            rotateX = tag.contains("rotateX") ? tag.getDouble("rotateX") : tag.getDouble(KEY_ROTATE_X);
            rotateY = tag.contains("rotateY") ? tag.getDouble("rotateY") : tag.getDouble(KEY_ROTATE_Y);
            rotateZ = tag.contains("rotateZ") ? tag.getDouble("rotateZ") : tag.getDouble(KEY_ROTATE_Z);
            scale = tag.contains("scale") ? tag.getDouble("scale") : tag.getDouble(KEY_SCALE);
            if (scale <= 0) {
                scale = 1;
            }
            autoSwitch = new AutoSwitchData(
                    tag.getBoolean(KEY_AUTO_SWITCH_ENABLED),
                    tag.getString(KEY_AUTO_SWITCH_PRESET),
                    tag.getInt(KEY_AUTO_SWITCH_COUNTDOWN),
                    tag.getInt(KEY_AUTO_SWITCH_DURATION),
                    tag.getBoolean(KEY_DEP_AUTO_SWITCH_ENABLED),
                    tag.getString(KEY_DEP_AUTO_SWITCH_PRESET),
                    tag.getInt(KEY_DEP_AUTO_SWITCH_COUNTDOWN),
                    tag.getInt(KEY_DEP_AUTO_SWITCH_DURATION),
                    tag.getBoolean(KEY_DEP_AUTO_SWITCH_UNTIL_CLOSE)
            );
        }

        @Override
        public void writeCompoundTag(CompoundTag tag) {
            super.writeCompoundTag(tag);
            tag.putString(KEY_SCREEN_ID, presetID == null ? "" : presetID);
            tag.putBoolean(KEY_HIDE_PLATFORM_NUMBER, hidePlatformNumber);
            tag.putDouble(KEY_OFFSET_X, offsetX);
            tag.putDouble(KEY_OFFSET_Y, offsetY);
            tag.putDouble(KEY_OFFSET_Z, offsetZ);
            tag.putDouble(KEY_ROTATE_X, rotateX);
            tag.putDouble(KEY_ROTATE_Y, rotateY);
            tag.putDouble(KEY_ROTATE_Z, rotateZ);
            tag.putDouble(KEY_SCALE, scale);
            tag.putBoolean(KEY_AUTO_SWITCH_ENABLED, autoSwitch.autoSwitchEnabled);
            tag.putString(KEY_AUTO_SWITCH_PRESET, autoSwitch.autoSwitchPreset);
            tag.putInt(KEY_AUTO_SWITCH_COUNTDOWN, autoSwitch.autoSwitchCountdown);
            tag.putInt(KEY_AUTO_SWITCH_DURATION, autoSwitch.autoSwitchDuration);
            tag.putBoolean(KEY_DEP_AUTO_SWITCH_ENABLED, autoSwitch.depAutoSwitchEnabled);
            tag.putString(KEY_DEP_AUTO_SWITCH_PRESET, autoSwitch.depAutoSwitchPreset);
            tag.putInt(KEY_DEP_AUTO_SWITCH_COUNTDOWN, autoSwitch.depAutoSwitchCountdown);
            tag.putInt(KEY_DEP_AUTO_SWITCH_DURATION, autoSwitch.depAutoSwitchDuration);
            tag.putBoolean(KEY_DEP_AUTO_SWITCH_UNTIL_CLOSE, autoSwitch.depAutoSwitchUntilClose);
        }

        @Override
        public int getMaxArrivals() {
            return MAX_ARRIVALS;
        }

        @Override
        public int getLinesPerArrival() {
            return 1;
        }

        public String getPresetID() { return presetID == null ? "" : presetID; }
        public void setPresetID(String presetID) {
            this.presetID = presetID == null ? "" : presetID;
            setChanged();
            syncData();
        }

        public boolean getHidePlatformNumber() { return hidePlatformNumber; }
        public void setHidePlatformNumber(boolean hidePlatformNumber) {
            this.hidePlatformNumber = hidePlatformNumber;
            setChanged();
            syncData();
        }

        public double getOffsetX() { return offsetX; }
        public double getOffsetY() { return offsetY; }
        public double getOffsetZ() { return offsetZ; }
        public double getRotateX() { return rotateX; }
        public double getRotateY() { return rotateY; }
        public double getRotateZ() { return rotateZ; }
        public double getScale() { return scale; }

        public void setProjectorTransform(double offsetX, double offsetY, double offsetZ,
                                          double rotateX, double rotateY, double rotateZ, double scale) {
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.offsetZ = offsetZ;
            this.rotateX = rotateX;
            this.rotateY = rotateY;
            this.rotateZ = rotateZ;
            this.scale = scale <= 0 ? 1 : scale;
            setChanged();
            syncData();
        }

        public AutoSwitchData getAutoSwitch() {
            return autoSwitch == null ? AutoSwitchData.EMPTY : autoSwitch;
        }

        public void setAutoSwitch(AutoSwitchData autoSwitch) {
            this.autoSwitch = autoSwitch == null ? AutoSwitchData.EMPTY : autoSwitch;
            setChanged();
            syncData();
        }
    }
}
