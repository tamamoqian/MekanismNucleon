package meknuc.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import meknuc.display.MeknucDisplayLayout;
import meknuc.display.MeknucDisplayTile;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;

public class MeknucDisplayRenderer implements BlockEntityRenderer<MeknucDisplayTile> {

    private static final int TEXT_COLOR = 0xFF3CFF7A;
    private static final float PLANE_OFFSET = 0.002F;

    private final Font font;

    public MeknucDisplayRenderer(BlockEntityRendererProvider.Context context) {
        this.font = context.getFont();
    }

    @Override
    public void render(MeknucDisplayTile tile, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
          int packedLight, int packedOverlay) {
        Direction facing = tile.getDirection();
        List<String> lines = tile.getLines();
        if (!tile.isMaster() || facing == null || facing.getAxis() == Direction.Axis.Y || lines.isEmpty()) {
            return;
        }
        float scale = MeknucDisplayLayout.PIXEL_SCALE;
        int width = tile.getPanelWidth();
        int height = tile.getPanelHeight();
        float centerX = 0.0F;
        float centerZ = 0.0F;
        switch (facing) {
            case NORTH -> {
                centerX = width / 2.0F;
                centerZ = -PLANE_OFFSET;
            }
            case SOUTH -> {
                centerX = width / 2.0F;
                centerZ = 1.0F + PLANE_OFFSET;
            }
            case WEST -> {
                centerZ = width / 2.0F;
                centerX = -PLANE_OFFSET;
            }
            case EAST -> {
                centerZ = width / 2.0F;
                centerX = 1.0F + PLANE_OFFSET;
            }
            default -> {
                return;
            }
        }
        poseStack.pushPose();
        poseStack.translate(centerX, height / 2.0F, centerZ);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        poseStack.scale(scale, -scale, scale);
        Matrix4f matrix = poseStack.last().pose();
        float left = -width / 2.0F / scale + MeknucDisplayLayout.TEXT_MARGIN / scale;
        float maxLineWidth = (width - MeknucDisplayLayout.TEXT_MARGIN * 2.0F) / scale;
        float top = -lines.size() * MeknucDisplayLayout.LINE_HEIGHT / 2.0F;
        for (int index = 0; index < lines.size(); index++) {
            String text = fit(lines.get(index), maxLineWidth);
            if (text.isEmpty()) {
                continue;
            }
            float y = top + index * MeknucDisplayLayout.LINE_HEIGHT;
            font.drawInBatch(Component.literal(text), left, y, TEXT_COLOR, false, matrix, buffer,
                  Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
        }
        poseStack.popPose();
    }

    private String fit(String text, float maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String suffix = "..";
        int end = text.length();
        while (end > 0 && font.width(text.substring(0, end) + suffix) > maxWidth) {
            end--;
        }
        return text.substring(0, end) + suffix;
    }

    @Override
    public AABB getRenderBoundingBox(MeknucDisplayTile tile) {
        BlockPos pos = tile.getBlockPos();
        Direction facing = tile.getDirection();
        int width = tile.getPanelWidth();
        int height = tile.getPanelHeight();
        int sizeX = facing != null && facing.getAxis() == Direction.Axis.Z ? width : 1;
        int sizeZ = facing != null && facing.getAxis() == Direction.Axis.X ? width : 1;
        return new AABB(pos.getX() - 0.5D, pos.getY() - 0.5D, pos.getZ() - 0.5D,
              pos.getX() + sizeX + 0.5D, pos.getY() + height + 0.5D, pos.getZ() + sizeZ + 0.5D);
    }
}
