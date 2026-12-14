package dev.solsupremo.item;

import dev.solsupremo.solar.SolarApi;
import dev.solsupremo.solar.SolarData;
import dev.solsupremo.solar.SolarLogic;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Clique direito: concede a Quirk Sol Supremo (consome o item). */
public class SolarEssenceItem extends Item {
    public SolarEssenceItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide || !(player instanceof ServerPlayer sp)) {
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        SolarData data = SolarApi.get(sp).orElse(null);
        if (data == null) {
            return InteractionResultHolder.fail(stack);
        }
        if (data.hasQuirk) {
            sp.displayClientMessage(Component.translatable("msg.solsupremo.already_has"), true);
            return InteractionResultHolder.fail(stack);
        }
        data.hasQuirk = true;
        data.auraEnabled = true;
        data.level = 0.0f;
        SolarLogic.sync(sp, data);
        level.playSound(null, sp.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 0.8f);
        sp.displayClientMessage(Component.translatable("msg.solsupremo.granted"), true);
        if (!sp.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.solsupremo.solar_essence.desc1"));
        tooltip.add(Component.translatable("item.solsupremo.solar_essence.desc2"));
    }
}
