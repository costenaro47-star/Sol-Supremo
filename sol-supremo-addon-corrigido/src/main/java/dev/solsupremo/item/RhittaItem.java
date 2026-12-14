package dev.solsupremo.item;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Machado Divino: Rhitta.
 * - Dano total 10 (1 base da mao + 9 do item), velocidade de ataque 1.0 (arma pesada).
 * - Inquebravel.
 * - Vinculado ao portador: o primeiro jogador que o empunhar vira o dono. Qualquer um pode
 *   dropar/pegar o item, mas so o dono consegue usa-lo (ver RhittaEvents).
 * - Passivas (RhittaEvents): fogo em todo alvo atingido e bonus de dano enquanto empunhado.
 */
public class RhittaItem extends Item {
    public static final double TOTAL_DAMAGE = 10.0;
    public static final double ATTACK_SPEED = 1.0;

    private static final String TAG_OWNER = "RhittaOwner";
    private static final String TAG_OWNER_NAME = "RhittaOwnerName";

    private final Multimap<Attribute, AttributeModifier> mainHandAttributes;

    public RhittaItem(Properties properties) {
        super(properties);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                "Weapon modifier", TOTAL_DAMAGE - 1.0, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                "Weapon modifier", ATTACK_SPEED - 4.0, AttributeModifier.Operation.ADDITION));
        this.mainHandAttributes = b.build();
    }

    // ------------------------------------------------------------ portador

    @Nullable
    public static UUID getOwner(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.hasUUID(TAG_OWNER) ? tag.getUUID(TAG_OWNER) : null;
    }

    @Nullable
    public static String getOwnerName(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(TAG_OWNER_NAME) ? tag.getString(TAG_OWNER_NAME) : null;
    }

    public static void bind(ItemStack stack, Player player) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putUUID(TAG_OWNER, player.getUUID());
        tag.putString(TAG_OWNER_NAME, player.getGameProfile().getName());
    }

    public static void unbind(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            tag.remove(TAG_OWNER);
            tag.remove(TAG_OWNER_NAME);
            if (tag.isEmpty()) {
                stack.setTag(null);
            }
        }
    }

    /** Sem dono (ainda nao vinculado) ou dono == jogador. */
    public static boolean canWield(ItemStack stack, Player player) {
        UUID owner = getOwner(stack);
        return owner == null || owner.equals(player.getUUID());
    }

    /** Vincula ao primeiro jogador que o empunhar (mao principal selecionada). */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!level.isClientSide && selected && entity instanceof ServerPlayer player
                && getOwner(stack) == null) {
            bind(stack, player);
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT,
                    SoundSource.PLAYERS, 1.0f, 0.6f);
            player.displayClientMessage(Component.translatable("msg.solsupremo.rhitta_bound"), true);
        }
    }

    // ------------------------------------------------------------ item

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? mainHandAttributes : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.solsupremo.rhitta.desc1"));
        tooltip.add(Component.translatable("item.solsupremo.rhitta.desc2"));
        String owner = getOwnerName(stack);
        tooltip.add(owner != null
                ? Component.translatable("item.solsupremo.rhitta.owner", owner)
                : Component.translatable("item.solsupremo.rhitta.unbound"));
    }
}
