package com.orexpansion.item.weapon.spiritgembell;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Quaternionf;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** 5 ô vuông xếp vòng, trong là đầu mob: chuột trái để gọi ra hoặc thu về. */
public class SoulWheelScreen extends Screen {
    private static final int HALF = 16;      // nửa cạnh ô
    private static final int RING = 58;
    private static final int INNER = 24;     // vòng tròn giữa
    /** Phải khớp thời gian hồi máu ở SoulSummons (chỉ để đếm ngược trên màn hình). */
    private static final float REGEN_SECONDS = 60.0F;

    /** Mob dựng riêng ở client, chỉ để vẽ đầu trong ô. */
    private final LivingEntity[] heads = new LivingEntity[SoulStorage.MAX_SOULS];
    private BellNetwork.Wheel data;
    private int age;

    public SoulWheelScreen(BellNetwork.Wheel data) {
        super(Component.translatable("gui.orexpansion.spiritgem_bell.wheel"));
        this.data = data;
        buildHeads();
    }

    void update(BellNetwork.Wheel fresh) {
        data = fresh;
        age = 0;
        buildHeads();
    }

    private void buildHeads() {
        Level level = Minecraft.getInstance().level;
        for (int i = 0; i < heads.length; i++) {
            heads[i] = null;
            if (level == null || i >= data.slots().size()) continue;
            BellNetwork.Slot slot = data.slots().get(i);
            try {
                EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(slot.type()));
                if (type == null || !(type.create(level) instanceof LivingEntity mob)) continue;
                if (slot.data() != null) {
                    CompoundTag saved = slot.data().copy();
                    saved.remove("CustomName");
                    saved.remove("anger");
                    mob.load(saved);
                }
                mob.setId(-1000 - i); // không trùng id với entity thật
                mob.yBodyRot = mob.yBodyRotO = 180;
                mob.yHeadRot = mob.yHeadRotO = 180;
                mob.setYRot(180);
                mob.yRotO = 180;
                mob.setXRot(0);
                heads[i] = mob;
            } catch (RuntimeException e) {
                heads[i] = null; // mob mod khác không dựng được ở client: ô hiện dấu ?
            }
        }
    }

    private int centerX(int i) {
        return width / 2 + (int) Math.round(Math.cos(Math.toRadians(-90 + i * 72)) * RING);
    }

    private int centerY(int i) {
        return height / 2 + (int) Math.round(Math.sin(Math.toRadians(-90 + i * 72)) * RING);
    }

    private int hovered(double x, double y) {
        for (int i = 0; i < SoulStorage.MAX_SOULS; i++) {
            if (Math.abs(x - centerX(i)) <= HALF && Math.abs(y - centerY(i)) <= HALF) return i;
        }
        return -1;
    }

    private float health(BellNetwork.Slot slot) {
        return slot.state() == SoulSummons.OUT ? slot.health()
                : Math.min(1.0F, slot.health() + age / 20.0F / REGEN_SECONDS);
    }

    private boolean recovering(BellNetwork.Slot slot) {
        return slot.state() == SoulSummons.RECOVERING && health(slot) < 1.0F;
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int i = hovered(x, y);
        if (button == 0 && i >= 0 && i < data.slots().size()) {
            BellNetwork.Slot slot = data.slots().get(i);
            if (!recovering(slot)) {
                boolean summoning = slot.state() != SoulSummons.OUT;
                BellNetwork.wheelClick(i);
                if (summoning) onClose(); // gọi ra thì đóng, thu về thì giữ UI
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int cx = width / 2, cy = height / 2;
        g.drawCenteredString(font, title, cx, cy - RING - HALF - 30, 0xC9A6FF);
        int over = hovered(mouseX, mouseY);

        // tia toả ra giữa các ô và vòng tròn ở tâm
        for (int i = 0; i < SoulStorage.MAX_SOULS; i++) {
            double angle = Math.toRadians(-90 + i * 72 + 36);
            for (int r = INNER; r < RING + HALF; r++) dot(g, cx, cy, angle, r, 0xA0E8C9A0);
        }
        for (int degree = 0; degree < 360; degree += 2) {
            dot(g, cx, cy, Math.toRadians(degree), INNER, 0xFFE8C9A0);
        }

        for (int i = 0; i < SoulStorage.MAX_SOULS; i++) {
            slot(g, i, centerX(i), centerY(i), i == over);
        }
        if (over >= 0 && over < data.slots().size()) {
            BellNetwork.Slot slot = data.slots().get(over);
            String state = recovering(slot)
                    ? (int) Math.ceil((1.0F - health(slot)) * REGEN_SECONDS) + "s"
                    : Math.round(health(slot) * 100) + "%";
            g.drawCenteredString(font, slot.name(), cx, cy - RING - HALF - 17, 0xFFFFFF);
            g.drawCenteredString(font, state, cx, cy - 4, 0x7FE8FF);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private static void dot(GuiGraphics g, int cx, int cy, double angle, int r, int color) {
        int x = cx + (int) Math.round(Math.cos(angle) * r);
        int y = cy + (int) Math.round(Math.sin(angle) * r);
        g.fill(x, y, x + 1, y + 1, color);
    }

    private void slot(GuiGraphics g, int i, int x, int y, boolean over) {
        BellNetwork.Slot slot = i < data.slots().size() ? data.slots().get(i) : null;
        boolean out = slot != null && slot.state() == SoulSummons.OUT;
        // viền vàng = đang ở ngoài, trắng = đang trỏ
        int frame = over ? 0xFFFFFFFF : out ? 0xFFFFC53D : 0xFF9A9AB0;
        g.fill(x - HALF, y - HALF, x + HALF, y + HALF, 0xFF15101F);
        g.fill(x - HALF + 1, y - HALF + 1, x + HALF - 1, y + HALF - 1, frame);
        g.fill(x - HALF + 3, y - HALF + 3, x + HALF - 3, y + HALF - 3, slot == null ? 0xFF201A2C : 0xFF2C2244);
        if (slot == null) return;

        LivingEntity mob = heads[i];
        if (mob == null) {
            g.drawCenteredString(font, "?", x, y - 4, 0xFFFFFF);
        } else {
            head(g, mob, x, y);
        }

        g.pose().pushPose();
        g.pose().translate(0, 0, 300); // vẽ đè lên model
        int left = x - HALF + 3, right = x + HALF - 3, bottom = y + HALF - 3;
        if (recovering(slot)) g.fill(left, y - HALF + 3, right, bottom, 0xB0000000);
        g.fill(left, bottom - 2, right, bottom, 0xFF000000);
        g.fill(left, bottom - 2, left + Math.round((right - left) * health(slot)), bottom,
                recovering(slot) ? 0xFF8888A0 : 0xFF46C46E);
        g.pose().popPose();
    }

    /** Phóng to mob quanh tầm mắt rồi cắt theo ô, nên trong ô chỉ còn đầu. */
    private static void head(GuiGraphics g, LivingEntity mob, int x, int y) {
        float size = Math.max(0.55F, Math.min(mob.getBbWidth(), mob.getBbHeight()));
        float center = mob.getEyeHeight();
        if (mob instanceof Slime) { // cả người là đầu
            size = mob.getBbWidth() * 1.1F;
            center = mob.getBbHeight() * 0.5F;
        } else if (mob instanceof Warden) {
            size = 1.25F;
        }
        int inner = HALF - 3;
        int scale = Math.max(1, Math.round(inner * 2 / size));
        g.enableScissor(x - inner, y - inner, x + inner, y + inner);
        InventoryScreen.renderEntityInInventory(g, x, y + Math.round(center * scale), scale,
                new Quaternionf().rotateZ((float) Math.PI), null, mob);
        g.disableScissor();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
