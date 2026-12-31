package meknuc.client.jei;

import java.util.List;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import meknuc.ballmill.MeknucBallMillBlocks;
import meknuc.ballmill.MeknucBallMillLang;
import meknuc.ballmill.MeknucBallMillRecipe;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeBlocks;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeLang;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

/** JEI 与界面进度条点击共用的配方查看类型（Holder 类型，与 Mekanism 的 JEI 分类方式一致）。 */
public final class MeknucRecipeViewerTypes {

    public static final IRecipeViewerRecipeType<MeknucHighSpeedGasCentrifugeRecipe> HIGH_SPEED_GAS_CENTRIFUGE =
          new SimpleViewerType<>(
                ResourceLocation.fromNamespaceAndPath("meknuc", "high_speed_gas_centrifuge"),
                MeknucHighSpeedGasCentrifugeRecipe.class,
                MeknucHighSpeedGasCentrifugeLang.JEI_TITLE.translate(),
                new ItemStack(MeknucHighSpeedGasCentrifugeBlocks.HIGH_SPEED_GAS_CENTRIFUGE.asItem()),
                List.of(MeknucHighSpeedGasCentrifugeBlocks.HIGH_SPEED_GAS_CENTRIFUGE.asItem()),
                200, 104);

    public static final IRecipeViewerRecipeType<MeknucBallMillRecipe> BALL_MILL =
          new SimpleViewerType<>(
                ResourceLocation.fromNamespaceAndPath("meknuc", "ball_mill"),
                MeknucBallMillRecipe.class,
                MeknucBallMillLang.JEI_TITLE.translate(),
                new ItemStack(MeknucBallMillBlocks.BALL_MILL.asItem()),
                List.of(MeknucBallMillBlocks.BALL_MILL.asItem()),
                176, 82);

    private MeknucRecipeViewerTypes() {
    }

    private record SimpleViewerType<T>(ResourceLocation id, Class<? extends T> recipeClass, Component title,
          ItemStack iconStack, List<ItemLike> workstations, int width, int height)
          implements IRecipeViewerRecipeType<T> {

        @Override
        public boolean requiresHolder() {
            return true;
        }

        @Override
        @Nullable
        public ResourceLocation icon() {
            return null;
        }

        @Override
        public int xOffset() {
            return 0;
        }

        @Override
        public int yOffset() {
            return 0;
        }

        @Override
        public Component getTextComponent() {
            return title;
        }
    }
}
