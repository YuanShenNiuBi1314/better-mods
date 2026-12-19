package net.better.core.modules.inventory;

import java.util.List;
import net.better.core.api.ClientGroupCache;
import net.better.core.api.Group;
import net.better.core.api.GroupService;
import net.better.core.api.client.Keys;
import net.better.core.net.BetterNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Group editor: create a group, add or remove item/block ids, browse existing groups.
 * All mutations are sent to the server, which owns groups.json and syncs the result back.
 */
public final class GroupScreen extends Screen {
    private static final int PAGE = 9;
    private static final int PANEL_WIDTH = 320;

    private final Screen parent;
    private EditBox nameBox;
    private EditBox idBox;
    private int index;
    private int page;
    private String status = "";

    public GroupScreen(Screen parent) {
        super(Component.literal("更好背包 · 组别配置"));
        this.parent = parent;
    }

    private List<Group> groups() {
        return ClientGroupCache.all();
    }

    private Group current() {
        List<Group> list = groups();
        if (list.isEmpty()) {
            return null;
        }
        index = Math.floorMod(index, list.size());
        return list.get(index);
    }

    @Override
    protected void init() {
        int left = this.width / 2 - PANEL_WIDTH / 2 + 12;
        int right = left + 172;
        this.clearWidgets();

        this.nameBox = new EditBox(this.font, left, 72, 164, 20, Component.literal("组别名"));
        this.nameBox.setMaxLength(24);
        this.addRenderableWidget(this.nameBox);

        this.addRenderableWidget(Button.builder(Component.literal("新建组别"), b -> createGroup())
                .pos(right + 8, 72).width(110).build());

        this.addRenderableWidget(Button.builder(Component.literal("<"), b -> cycle(-1))
                .pos(left, 100).width(26).build());
        this.addRenderableWidget(Button.builder(Component.literal(">"), b -> cycle(1))
                .pos(left + 32, 100).width(26).build());
        this.addRenderableWidget(Button.builder(Component.literal("删除当前组别"), b -> deleteGroup())
                .pos(right + 8, 100).width(110).build());

        this.idBox = new EditBox(this.font, left, 140, 164, 20, Component.literal("物品或方块 ID"));
        this.idBox.setMaxLength(80);
        this.addRenderableWidget(this.idBox);
        this.addRenderableWidget(Button.builder(Component.literal("加入物品"), b -> addItem())
                .pos(right + 8, 140).width(52).build());
        this.addRenderableWidget(Button.builder(Component.literal("加入方块"), b -> addBlock())
                .pos(right + 66, 140).width(52).build());
        this.addRenderableWidget(Button.builder(Component.literal("移除"), b -> removeItem())
                .pos(right + 8, 164).width(52).build());
        this.addRenderableWidget(Button.builder(Component.literal("上一页"), b -> this.page = Math.max(0, this.page - 1))
                .pos(right + 66, 164).width(52).build());
        this.addRenderableWidget(Button.builder(Component.literal("下一页"), b -> this.page++)
                .pos(right + 8, 188).width(110).build());
        this.addRenderableWidget(Button.builder(Component.literal("完成"), b -> this.onClose())
                .pos(this.width / 2 - 40, this.height - 32).width(80).build());

        this.setInitialFocus(this.nameBox);
        if (this.minecraft != null && this.minecraft.getConnection() != null) {
            PacketDistributor.sendToServer(BetterNetwork.syncRequest());
        }
    }

    private void createGroup() {
        String name = this.nameBox.getValue().trim();
        if (name.isEmpty()) {
            this.status = "先输入组别名";
            return;
        }
        PacketDistributor.sendToServer(BetterNetwork.createGroupRequest(name));
        this.status = "已请求新建组别：" + name;
    }

    private void cycle(int delta) {
        List<Group> list = groups();
        if (list.isEmpty()) {
            this.index = 0;
            return;
        }
        this.index = Math.floorMod(this.index + delta, list.size());
        this.page = 0;
    }

    private void addItem() {
        Group group = current();
        if (group == null) {
            this.status = "还没有组别，先新建一个";
            return;
        }
        String id = this.idBox.getValue().trim();
        if (id.isEmpty()) {
            this.status = "先输入物品 ID，例如 minecraft:redstone";
            return;
        }
        PacketDistributor.sendToServer(BetterNetwork.addItemRequest(group.id, id));
        this.status = "已请求把 " + GroupService.normalizeId(id) + " 加入 " + group.name;
    }

    private void addBlock() {
        Group group = current();
        if (group == null) {
            this.status = "还没有组别，先新建一个";
            return;
        }
        String id = this.idBox.getValue().trim();
        if (id.isEmpty()) {
            this.status = "先输入方块 ID，例如 minecraft:stone_bricks";
            return;
        }
        PacketDistributor.sendToServer(BetterNetwork.addItemRequest(group.id, id));
        this.status = "已请求把方块 " + GroupService.normalizeId(id) + " 加入 " + group.name;
    }

    private void removeItem() {
        Group group = current();
        if (group == null) {
            this.status = "还没有组别";
            return;
        }
        String id = this.idBox.getValue().trim();
        if (id.isEmpty()) {
            this.status = "先输入要移除的 ID";
            return;
        }
        PacketDistributor.sendToServer(BetterNetwork.removeItemRequest(group.id, id));
        this.status = "已请求从 " + group.name + " 移除 " + GroupService.normalizeId(id);
    }

    private void deleteGroup() {
        Group group = current();
        if (group == null) {
            this.status = "没有可删除的组别";
            return;
        }
        PacketDistributor.sendToServer(BetterNetwork.deleteGroupRequest(group.id));
        this.status = "已请求删除组别 " + group.name;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xC0101010);
        int panelLeft = this.width / 2 - PANEL_WIDTH / 2;
        graphics.fill(panelLeft, 56, panelLeft + PANEL_WIDTH, this.height - 44, 0x80202020);
        super.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(this.font, this.title, this.width / 2, 34, 0xFFE8C55A);

        List<Group> list = groups();
        if (list.isEmpty()) {
            graphics.drawString(this.font, "还没有组别：输入名字后点“新建组别”", panelLeft + 12, 130, 0xFFFF8080, true);
        } else {
            Group group = current();
            String header = "组别 " + (this.index + 1) + "/" + list.size() + "：" + group.name + "  [" + group.id + "]";
            graphics.drawString(this.font, header, panelLeft + 12, 128, 0xFFFFFFFF, true);
            String rule = "规则：" + group.rule + "   标签：" + group.tags.size() + "   物品：" + group.items.size();
            graphics.drawString(this.font, rule, panelLeft + 12, 214, 0xFFAAAAAA, true);
            int start = this.page * PAGE;
            int y = 232;
            int count = 0;
            for (int i = start; i < group.items.size() && count < PAGE; i++, count++) {
                graphics.drawString(this.font, "· " + group.items.get(i), panelLeft + 16, y, 0xFFB0E0B0, true);
                y += 11;
            }
            if (start >= group.items.size()) {
                graphics.drawString(this.font, "（本页没有更多物品）", panelLeft + 16, 232, 0xFF777777, true);
            }
            int pages = Math.max(1, (group.items.size() + PAGE - 1) / PAGE);
            graphics.drawString(this.font, "第 " + (this.page + 1) + "/" + pages + " 页", panelLeft + 12, this.height - 60, 0xFF888888, true);
        }

        graphics.drawString(this.font, "说明：潜影盒/精妙背包用铁砧改成组别名；箱子/末影箱/铜箱子用普通告示牌首行写组别名", panelLeft + 4, 44, 0xFF999999, true);
        graphics.drawString(this.font, "Ctrl+Shift+左键点击背包页 = 一键转移    " + Keys.pretty(BetterConfigKey()), panelLeft + 4, this.height - 46, 0xFF999999, true);
        if (!this.status.isEmpty()) {
            graphics.drawString(this.font, this.status, panelLeft + 4, this.height - 26, 0xFF7FCF7F, true);
        }
    }

    private String BetterConfigKey() {
        String claimed = net.better.core.api.BetterConfig.get().claimedConfigKey;
        return claimed == null || claimed.isEmpty() ? "配置界面热键未声明" : claimed;
    }

    @Override
    public void onClose() {
        if (this.parent != null) {
            this.minecraft.setScreen(this.parent);
        } else {
            this.minecraft.setScreen(null);
        }
    }
}
