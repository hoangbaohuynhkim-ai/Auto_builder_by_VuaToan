package com.example.autobuilder.modules;

import com.example.autobuilder.AutoBuilderAddon;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

public class AutoBuilderModule extends Module {
    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Block> blockSetting = sgGeneral.add(new BlockSetting.Builder()
        .name("block")
        .description("Loai block dung de xay.")
        .defaultValue(Blocks.OBSIDIAN)
        .build()
    );

    private final Setting<Integer> widthSetting = sgGeneral.add(new IntSetting.Builder()
        .name("chieu-rong")
        .description("Chieu rong khu vuc xay (X).")
        .defaultValue(5)
        .min(1).sliderRange(1, 32)
        .build()
    );

    private final Setting<Integer> lengthSetting = sgGeneral.add(new IntSetting.Builder()
        .name("chieu-dai")
        .description("Chieu dai khu vuc xay (Z).")
        .defaultValue(5)
        .min(1).sliderRange(1, 32)
        .build()
    );

    private final Setting<Integer> heightSetting = sgGeneral.add(new IntSetting.Builder()
        .name("so-tang")
        .description("So lop/tang xay tu duoi len.")
        .defaultValue(3)
        .min(1).sliderRange(1, 32)
        .build()
    );

    private final Setting<Boolean> hollowSetting = sgGeneral.add(new BoolSetting.Builder()
        .name("chi-xay-vien")
        .description("Chi xay vien ngoai cung (tuong/khung) thay vi dac ruot.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> rotateSetting = sgGeneral.add(new BoolSetting.Builder()
        .name("tu-xoay")
        .description("Tu dong xoay goc nhin ve block can dat.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Boolean> autoSupplySetting = sgGeneral.add(new BoolSetting.Builder()
        .name("tu-cap-block")
        .description("Tu dong chuyen block tu tui do vao hotbar.")
        .defaultValue(true)
        .build()
    );

    private final Setting<Integer> blocksPerTick = sgGeneral.add(new IntSetting.Builder()
        .name("block-moi-tick")
        .description("So block dat toi da moi tick.")
        .defaultValue(2)
        .min(1).sliderRange(1, 10)
        .build()
    );

    private final Setting<Integer> delayTicks = sgGeneral.add(new IntSetting.Builder()
        .name("delay-tick")
        .description("Do tre giua cac lan dat block (tick).")
        .defaultValue(1)
        .min(0).sliderRange(0, 20)
        .build()
    );

    private final List<BlockPos> queue = new ArrayList<>();
    private BlockPos origin;
    private int timer = 0;

    public AutoBuilderModule() {
        super(AutoBuilderAddon.CATEGORY, "auto-builder", "Tu dong xay theo tung tang, tu xoay va cap block.");
    }

    @Override
    public void onActivate() {
        if (mc.player == null || mc.level == null) {
            toggle();
            return;
        }
        origin = mc.player.blockPosition().offset(2, 0, 2);
        rebuildQueue();
        timer = 0;
    }

    private void rebuildQueue() {
        queue.clear();
        int w = widthSetting.get();
        int l = lengthSetting.get();
        int h = heightSetting.get();
        boolean hollow = hollowSetting.get();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                for (int z = 0; z < l; z++) {
                    if (hollow) {
                        boolean isBorder = (x == 0 || x == w - 1 || z == 0 || z == l - 1);
                        if (!isBorder) continue;
                    }
                    queue.add(origin.offset(x, y, z));
                }
            }
        }
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null) return;

        if (timer > 0) {
            timer--;
            return;
        }

        if (queue.isEmpty()) {
            info("Da xay xong!");
            toggle();
            return;
        }

        Block targetBlock = blockSetting.get();
        if (!(targetBlock.asItem() instanceof BlockItem)) {
            error("Block khong hop le.");
            toggle();
            return;
        }

        int placedThisTick = 0;

        while (!queue.isEmpty() && placedThisTick < blocksPerTick.get()) {
            BlockPos pos = queue.get(0);

            if (!mc.level.getBlockState(pos).canBeReplaced()) {
                queue.remove(0);
                continue;
            }

            FindItemResult item = InvUtils.findInHotbar(stack -> stack.getItem() instanceof BlockItem && ((BlockItem) stack.getItem()).getBlock() == targetBlock);

            if (!item.found() && autoSupplySetting.get()) {
                FindItemResult invItem = InvUtils.find(stack -> stack.getItem() instanceof BlockItem && ((BlockItem) stack.getItem()).getBlock() == targetBlock);
                if (invItem.found()) {
                    InvUtils.move().from(invItem.slot()).toHotbar(mc.player.getInventory().selected);
                    item = InvUtils.findInHotbar(stack -> stack.getItem() instanceof BlockItem && ((BlockItem) stack.getItem()).getBlock() == targetBlock);
                }
            }

            if (!item.found()) {
                warning("Het block %s trong hotbar/tui do!", targetBlock.getName().getString());
                return;
            }

            if (rotateSetting.get()) {
                Rotations.rotate(Rotations.getYaw(pos), Rotations.getPitch(pos));
            }

            boolean placed = BlockUtils.place(pos, item, rotateSetting.get(), 0, true);
            if (placed) {
                queue.remove(0);
                placedThisTick++;
            } else {
                queue.remove(0);
                queue.add(pos);
                break;
            }
        }

        timer = delayTicks.get();
    }
}
 
