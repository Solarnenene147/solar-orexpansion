package com.orexpansion.item.weapon.dreadsteelturret;

import com.orexpansion.OrExpansion;
import com.orexpansion.registry.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Đăng ký chỉ số, renderer và model phụ của ụ súng. */
@Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class DreadTurretSetup {

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.DREADSTEEL_TURRET.get(), DreadsteelTurretEntity.attributes().build());
    }

    @Mod.EventBusSubscriber(modid = OrExpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class Client {
        @SubscribeEvent
        public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.DREADSTEEL_TURRET.get(), DreadsteelTurretRenderer::new);
            event.registerEntityRenderer(ModEntities.DREAD_BOLT.get(), context -> new com.orexpansion.client.mesh.MeshProjectileRenderer<DreadBoltEntity>(context,
                    bolt -> bolt.isFlame() ? com.orexpansion.client.mesh.ProjectileMeshes.DREAD_BOLT_FLAME
                            : com.orexpansion.client.mesh.ProjectileMeshes.DREAD_BOLT, 30.0F, 1.0F));
        }

        @SubscribeEvent
        public static void models(ModelEvent.RegisterAdditional event) {
            event.register(DreadsteelTurretRenderer.BASE);
            event.register(DreadsteelTurretRenderer.HEAD);
            event.register(DreadsteelTurretRenderer.BASE_FLAME);
            event.register(DreadsteelTurretRenderer.HEAD_FLAME);
        }
    }
}
