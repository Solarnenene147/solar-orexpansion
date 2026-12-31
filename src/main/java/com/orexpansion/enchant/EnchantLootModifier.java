package com.orexpansion.enchant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.orexpansion.OrExpansion;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Set;

/** Thêm sách phù phép vũ khí vào rương vanilla; tier càng cao càng hiếm và ở nơi càng nguy hiểm. */
public class EnchantLootModifier extends LootModifier {

    public static final Codec<EnchantLootModifier> CODEC = RecordCodecBuilder.create(
            instance -> codecStart(instance).apply(instance, EnchantLootModifier::new));

    public static final DeferredRegister<Codec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, OrExpansion.MOD_ID);

    static {
        SERIALIZERS.register("enchant_books", () -> CODEC);
    }

    private record Pool(int tier, float chance, Set<String> chests) {}

    /** chance = tỉ lệ mỗi rương. */
    private static final List<Pool> POOLS = List.of(
            new Pool(1, 0.06F, Set.of("simple_dungeon", "abandoned_mineshaft", "shipwreck_treasure",
                    "desert_pyramid", "jungle_temple")),
            new Pool(2, 0.04F, Set.of("stronghold_corridor", "stronghold_crossing", "stronghold_library",
                    "pillager_outpost", "underwater_ruin_big", "buried_treasure", "nether_bridge")),
            new Pool(3, 0.025F, Set.of("woodland_mansion", "bastion_other", "bastion_bridge",
                    "bastion_hoglin_stable")),
            new Pool(4, 0.015F, Set.of("bastion_treasure", "ancient_city", "end_city_treasure")),
            new Pool(5, 0.005F, Set.of("ancient_city", "end_city_treasure")));

    public EnchantLootModifier(LootItemCondition[] conditions) {
        super(conditions);
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        String table = context.getQueriedLootTableId().toString();
        if (!table.startsWith("minecraft:chests/")) return loot;
        String chest = table.substring("minecraft:chests/".length());
        RandomSource random = context.getRandom();
        for (Pool pool : POOLS) {
            if (!pool.chests().contains(chest) || random.nextFloat() >= pool.chance()) continue;
            List<ModEnchantments.Def> defs = ModEnchantments.DEFS.values().stream()
                    .filter(d -> d.tier() == pool.tier()).toList();
            ModEnchantments.Def def = defs.get(random.nextInt(defs.size()));
            float roll = random.nextFloat();
            int level = roll < 0.70F ? 1 : roll < 0.95F ? 2 : 3;
            loot.add(EnchantedBookItem.createForEnchantment(
                    new EnchantmentInstance(ModEnchantments.ALL.get(def.weapon()).get(), level)));
        }
        return loot;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
