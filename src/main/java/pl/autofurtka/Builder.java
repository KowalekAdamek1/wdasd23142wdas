package pl.autofurtka;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Map;

public class Builder {
    /** Po ilu tickach można ponownie spróbować w tym samym miejscu. */
    private static final int RETRY_TICKS = 30;

    private final Map<BlockPos, Long> cooldown = new HashMap<>();
    private long time;
    private long nextAction;
    private BlockPos toOpen;
    private Block toOpenBlock;
    private Object lastWorld;

    public static Block block(String id) {
        Identifier identifier = Identifier.tryParse(id.trim());
        return identifier == null ? null : Registries.BLOCK.getOptionalValue(identifier).orElse(null);
    }

    public void tick(MinecraftClient client) {
        time++;
        if (client.world != lastWorld) {
            lastWorld = client.world;
            cooldown.clear();
            toOpen = null;
        }
        Config config = AutoFurtkaClient.config;
        ClientPlayerEntity player = client.player;
        if (!config.enabled || player == null || client.world == null || client.interactionManager == null) {
            toOpen = null;
            return;
        }
        // W menu i podczas kucania mod czeka.
        if (client.currentScreen != null || player.isSneaking() || time < nextAction) return;
        cooldown.values().removeIf(until -> until <= time);

        if (toOpen != null) {
            open(client, player);
            return;
        }

        if (config.onlyCrosshair) {
            if (client.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
                tryPlace(client, player, hit.getBlockPos());
            }
            return;
        }

        int r = config.range;
        BlockPos center = player.getBlockPos();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.iterate(center.add(-r, -r, -r), center.add(r, r + 1, r))) {
            if (rule(client, pos) == null) continue;
            double distance = player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos));
            if (distance < bestDistance) {
                BlockPos candidate = pos.toImmutable();
                if (canUse(client, player, candidate)) {
                    best = candidate;
                    bestDistance = distance;
                }
            }
        }
        if (best != null) tryPlace(client, player, best);
    }

    /** Reguła pasująca do bloku pod pos, jeśli nad nim jest wolne miejsce. */
    private Config.Rule rule(MinecraftClient client, BlockPos pos) {
        BlockState state = client.world.getBlockState(pos);
        if (!client.world.getBlockState(pos.up()).isReplaceable()) return null;
        for (Config.Rule rule : AutoFurtkaClient.config.rules) {
            Block detect = block(rule.detect);
            Block place = block(rule.place);
            // detect == place dałoby wieżę bez końca, więc taką regułę pomijamy
            if (detect != null && place != null && detect != place && state.isOf(detect)) return rule;
        }
        return null;
    }

    private boolean canUse(MinecraftClient client, ClientPlayerEntity player, BlockPos pos) {
        if (cooldown.containsKey(pos.up())) return false;
        // nie stawiamy bloku tam, gdzie stoi gracz
        BlockPos feet = player.getBlockPos();
        if (pos.up().equals(feet) || pos.up().equals(feet.up())) return false;
        double reach = Math.min(AutoFurtkaClient.config.range, player.getBlockInteractionRange());
        return player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos).add(0, 0.5, 0)) <= reach * reach;
    }

    private void tryPlace(MinecraftClient client, ClientPlayerEntity player, BlockPos base) {
        Config.Rule rule = rule(client, base);
        if (rule == null || !canUse(client, player, base)) return;
        Block place = block(rule.place);
        BlockPos target = base.up();
        if (!place.getDefaultState().canPlaceAt(client.world, target)) return;

        int slot = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = player.getInventory().getStack(i);
            if (stack.getItem() instanceof BlockItem item && item.getBlock() == place) {
                slot = i;
                break;
            }
        }
        if (slot < 0) return; // brak bloku na pasku

        int previous = player.getInventory().getSelectedSlot();
        player.getInventory().setSelectedSlot(slot);
        Vec3d point = Vec3d.ofCenter(base).add(0, 0.5, 0);
        BlockHitResult hit = new BlockHitResult(point, Direction.UP, base, false);
        ActionResult result = client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit);
        if (result.isAccepted()) {
            player.swingHand(Hand.MAIN_HAND);
            if (rule.open) {
                toOpen = target;
                toOpenBlock = place;
            }
        }
        player.getInventory().setSelectedSlot(previous);
        cooldown.put(target, time + RETRY_TICKS);
        nextAction = time + AutoFurtkaClient.config.delay;
    }

    private void open(MinecraftClient client, ClientPlayerEntity player) {
        BlockPos pos = toOpen;
        toOpen = null;
        BlockState state = client.world.getBlockState(pos);
        if (!state.isOf(toOpenBlock) || !state.contains(Properties.OPEN) || state.get(Properties.OPEN)) return;
        // żelaznych drzwi i klap nie da się otworzyć ręką
        if (state.isOf(Blocks.IRON_DOOR) || state.isOf(Blocks.IRON_TRAPDOOR)) return;

        BlockHitResult hit = new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false);
        if (client.interactionManager.interactBlock(player, Hand.MAIN_HAND, hit).isAccepted()) {
            player.swingHand(Hand.MAIN_HAND);
        }
        nextAction = time + AutoFurtkaClient.config.delay;
    }
}
