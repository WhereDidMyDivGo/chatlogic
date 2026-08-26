package com.github.wheredidmydivgo.chatlogic;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

public final class ChatLogicConfigScreen extends Screen {
    private final Screen parent;

    private CyclingButtonWidget<Boolean> globalEnabledBtn;
    private ButtonWidget openCfgBtn;
    private ButtonWidget addTriggerBtn;
    private ButtonWidget doneBtn;
    private TextFieldWidget searchField;
    private String searchQuery = "";

    private final List<TriggerRow> triggerRows = new ArrayList<>();
    private int triggersScrollPx = 0;

    private static final int TOP_BAR_Y = 18;
    private static final int BTN_H = 20;
    private static final int ROW_H = 24;
    private static final int LIST_TOP_PAD = 10;

    public static Screen create(Screen parent) {
        return new ChatLogicConfigScreen(parent);
    }

    private ChatLogicConfigScreen(Screen parent) {
        super(Text.literal("ChatLogic"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        ChatLogicConfig cfg = ConfigStore.CONFIG;
        if (cfg.triggers == null) cfg.triggers = new ArrayList<>();

        globalEnabledBtn = CyclingButtonWidget.onOffBuilder(cfg.enabled)
                .build(10, TOP_BAR_Y, 120, BTN_H, Text.literal("Enabled"), (btn, v) -> {
                    cfg.enabled = v;
                    ConfigStore.save();
                });
        addDrawableChild(globalEnabledBtn);

        openCfgBtn = ButtonWidget.builder(Text.literal("Open config"), b -> openConfigFile())
                .dimensions(140, TOP_BAR_Y, 160, BTN_H)
                .build();
        addDrawableChild(openCfgBtn);

        addTriggerBtn = ButtonWidget.builder(Text.literal("Add trigger"), b -> {
                    TriggerConfig t = new TriggerConfig();
                    t.enabled = true;
                    t.match = "";
                    if (t.responses == null) t.responses = new ArrayList<>();
                    t.responses.clear();
                    t.responses.add("");
                    t.delayMin = 100;
                    t.delayMax = 1000;

                    int newIndex = cfg.triggers.size();
                    cfg.triggers.add(t);
                    ConfigStore.save();

                    MinecraftClient.getInstance().setScreen(new TriggerEditScreen(this, newIndex));
                })
                .dimensions(310, TOP_BAR_Y, 110, BTN_H)
                .build();
        addDrawableChild(addTriggerBtn);

            int searchWidth = Math.min(140, Math.max(40, this.width - 20));
            searchField = new TextFieldWidget(textRenderer, this.width - searchWidth - 10, TOP_BAR_Y, searchWidth, BTN_H, Text.literal("Search triggers"));
            searchField.setMaxLength(256);
            searchField.setText(searchQuery);
            searchField.setPlaceholder(Text.literal("Search triggers"));
            searchField.setChangedListener(value -> {
                searchQuery = value;
                triggersScrollPx = 0;
                rebuildTriggerRows();
            });
            addDrawableChild(searchField);

        doneBtn = ButtonWidget.builder(ScreenTexts.DONE, b -> close())
                .dimensions(this.width / 2 - 50, this.height - 26, 100, 20)
                .build();
        addDrawableChild(doneBtn);

        rebuildTriggerRows();
        clampTriggersScroll();
        updateTriggerRowPositions();
    }

    private void rebuildTriggerRows() {
        for (TriggerRow row : triggerRows) {
            if (row == null) continue;
            remove(row.title);
            remove(row.enabledBtn);
            remove(row.editBtn);
            remove(row.deleteBtn);
        }
        triggerRows.clear();

        ChatLogicConfig cfg = ConfigStore.CONFIG;
        if (cfg.triggers == null) cfg.triggers = new ArrayList<>();

        String query = searchQuery.trim().toLowerCase(java.util.Locale.ROOT);
        for (int i = 0; i < cfg.triggers.size(); i++) {
            TriggerConfig trigger = cfg.triggers.get(i);
            String match = trigger == null || trigger.match == null ? "" : trigger.match;
            if (!query.isEmpty() && !match.toLowerCase(java.util.Locale.ROOT).contains(query)) continue;

            TriggerRow row = new TriggerRow(i);
            triggerRows.add(row);
            addDrawableChild(row.title);
            addDrawableChild(row.enabledBtn);
            addDrawableChild(row.editBtn);
            addDrawableChild(row.deleteBtn);
        }

        clampTriggersScroll();
        updateTriggerRowPositions();
    }

    private void clampTriggersScroll() {
        int listTop = TOP_BAR_Y + BTN_H + LIST_TOP_PAD;
        int listBottom = this.height - 34;
        int viewH = Math.max(0, listBottom - listTop);

        int contentH = triggerRows.size() * ROW_H;
        int maxScroll = Math.max(0, contentH - viewH);

        if (triggersScrollPx < 0) triggersScrollPx = 0;
        if (triggersScrollPx > maxScroll) triggersScrollPx = maxScroll;
    }

    private void updateTriggerRowPositions() {
        int listTop = TOP_BAR_Y + BTN_H + LIST_TOP_PAD;
        int listBottom = this.height - 34;
        int viewH = Math.max(0, listBottom - listTop);

        int left = 10;
        int right = this.width - 10;

        for (int i = 0; i < triggerRows.size(); i++) {
            TriggerRow row = triggerRows.get(i);
            int y = listTop + i * ROW_H - triggersScrollPx;

            boolean visible = y + ROW_H > listTop && y < listTop + viewH;

            row.visible = visible;
            row.y = y;

            int btnY = y + 2;

            row.deleteBtn.setX(right - 60);
            row.deleteBtn.setY(btnY);

            row.editBtn.setX(right - 60 - 64);
            row.editBtn.setY(btnY);

            row.enabledBtn.setX(right - 60 - 64 - 72);
            row.enabledBtn.setY(btnY);

            int titleLeft = left + 4;
            int titleRight = row.enabledBtn.getX() - 8;
            int titleW = Math.max(10, titleRight - titleLeft);

            row.title.setX(titleLeft);
            row.title.setY(y + 4);
            row.title.setWidth(titleW);
            row.title.setHeight(16);

            TriggerConfig t = safeTrigger(row.index);
            String title = "";
            if (t != null) {
                String m = safe(t.match).trim();
                title = m.isEmpty() ? "" : m;
            }
            row.title.setMessage(Text.literal(title));

            row.title.visible = visible;
            row.enabledBtn.visible = visible;
            row.editBtn.visible = visible;
            row.deleteBtn.visible = visible;

            row.title.active = false;
            row.enabledBtn.active = visible;
            row.editBtn.active = visible;
            row.deleteBtn.active = visible;
        }
    }

    private void openConfigFile() {
        try {
            Util.getOperatingSystem().open(ConfigStore.getFilePath().toFile());
        } catch (Exception ignored) {}
    }

    private void editTrigger(int index) {
        MinecraftClient.getInstance().setScreen(new TriggerEditScreen(this, index));
    }

    void onTriggerEdited() {
        rebuildTriggerRows();
    }

    private void deleteTrigger(int index) {
        ChatLogicConfig cfg = ConfigStore.CONFIG;
        if (cfg.triggers == null) return;
        if (index < 0 || index >= cfg.triggers.size()) return;

        cfg.triggers.remove(index);
        ConfigStore.save();

        rebuildTriggerRows();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int listTop = TOP_BAR_Y + BTN_H + LIST_TOP_PAD;
        int listBottom = this.height - 34;

        if (mouseY >= listTop && mouseY <= listBottom) {
            triggersScrollPx -= (int) (verticalAmount * 18);
            clampTriggersScroll();
            updateTriggerRowPositions();
            return true;
        }

        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void close() {
        ConfigStore.save();
        MinecraftClient.getInstance().setScreen(parent);
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderBackground(context, mouseX, mouseY, delta);

        int listTop = TOP_BAR_Y + BTN_H + LIST_TOP_PAD;
        int listBottom = this.height - 34;

        context.fill(8, listTop - 2, this.width - 8, listBottom, 0x55000000);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        updateTriggerRowPositions();
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 6, 0xFFFFFFFF);
    }

    private TriggerConfig safeTrigger(int index) {
        ChatLogicConfig cfg = ConfigStore.CONFIG;
        if (cfg.triggers == null) return null;
        if (index < 0 || index >= cfg.triggers.size()) return null;
        return cfg.triggers.get(index);
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private static final class TriggerTitleWidget extends ClickableWidget {
        private final TextRenderer tr;

        TriggerTitleWidget(TextRenderer tr, int x, int y, int width, int height, Text message) {
            super(x, y, width, height, message);
            this.tr = tr;
            setAlpha(1.0f);
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
            Text msg = getMessage();
            if (msg == null) return;
            int ty = getY() + 4;
            context.drawTextWithShadow(tr, msg, getX(), ty, 0xFFE0E0E0);
        }

        @Override
        protected void appendClickableNarrations(net.minecraft.client.gui.screen.narration.NarrationMessageBuilder builder) {}
    }

    private final class TriggerRow {
        final int index;
        final TriggerTitleWidget title;
        final CyclingButtonWidget<Boolean> enabledBtn;
        final ButtonWidget editBtn;
        final ButtonWidget deleteBtn;

        boolean visible = true;
        int y = 0;

        TriggerRow(int index) {
            this.index = index;

            TriggerConfig t = safeTrigger(index);
            boolean initial = t != null && t.enabled;

            title = new TriggerTitleWidget(ChatLogicConfigScreen.this.textRenderer, 0, 0, 120, 16, Text.literal(""));

            enabledBtn = CyclingButtonWidget.onOffBuilder(initial)
                    .build(0, 0, 68, 20, Text.literal("Enabled"), (btn, v) -> {
                        TriggerConfig tt = safeTrigger(this.index);
                        if (tt != null) tt.enabled = v;
                        ConfigStore.save();
                    });

            editBtn = ButtonWidget.builder(Text.literal("Edit"), b -> editTrigger(this.index))
                    .dimensions(0, 0, 60, 20)
                    .build();

            deleteBtn = ButtonWidget.builder(Text.literal("Delete"), b -> deleteTrigger(this.index))
                    .dimensions(0, 0, 60, 20)
                    .build();
        }
    }

    static final class TriggerEditScreen extends Screen {
        private final ChatLogicConfigScreen parent;
        private final int index;

        private CyclingButtonWidget<Boolean> enabledBtn;
        private TextFieldWidget matchField;

        private DelaySlider minSlider;
        private DelaySlider maxSlider;

        private ButtonWidget addRespBtn;
        private ButtonWidget saveBtn;

        private final List<ResponseRow> responseRows = new ArrayList<>();
        private int respScrollPx = 0;

        private int pendingFocusRespIndex = -1;

        private static final int TOP_Y = 18;
        private static final int RESP_ROW_H = 24;

        TriggerEditScreen(ChatLogicConfigScreen parent, int index) {
            super(Text.literal("Edit trigger"));
            this.parent = parent;
            this.index = index;
        }

        private TriggerConfig trigger() {
            ChatLogicConfig cfg = ConfigStore.CONFIG;
            if (cfg.triggers == null) return null;
            if (index < 0 || index >= cfg.triggers.size()) return null;
            return cfg.triggers.get(index);
        }

        @Override
        protected void init() {
            TriggerConfig t = trigger();
            if (t == null) {
                close();
                return;
            }

            int x = 10;
            int y = TOP_Y;

            enabledBtn = CyclingButtonWidget.onOffBuilder(t.enabled)
                    .build(x, y, 120, 20, Text.literal("Enabled"), (btn, v) -> {
                        TriggerConfig tt = trigger();
                        if (tt != null) tt.enabled = v;
                        ConfigStore.save();
                    });
            addDrawableChild(enabledBtn);

            matchField = new TextFieldWidget(textRenderer, x, y + 28, this.width - 20, 20, Text.literal(""));
            matchField.setMaxLength(256);
            matchField.setText(t.match == null ? "" : t.match);
            matchField.setChangedListener(v -> {
                TriggerConfig tt = trigger();
                if (tt != null) tt.match = v;
                ConfigStore.save();
                parent.onTriggerEdited();
            });
            addDrawableChild(matchField);

            setFocused(matchField);
            matchField.setFocused(true);

            int sliderY = y + 28 + 30;

            minSlider = new DelaySlider(x, sliderY, this.width - 20, 20, "Delay min", t.delayMin, v -> {
                TriggerConfig tt = trigger();
                if (tt == null) return;
                tt.delayMin = v;
                if (tt.delayMax < tt.delayMin) tt.delayMax = tt.delayMin;
                maxSlider.sync(tt.delayMax);
                ConfigStore.save();
            });
            addDrawableChild(minSlider);

            maxSlider = new DelaySlider(x, sliderY + 24, this.width - 20, 20, "Delay max", t.delayMax, v -> {
                TriggerConfig tt = trigger();
                if (tt == null) return;
                tt.delayMax = v;
                if (tt.delayMax < tt.delayMin) tt.delayMin = tt.delayMax;
                minSlider.sync(tt.delayMin);
                ConfigStore.save();
            });
            addDrawableChild(maxSlider);

            CyclingButtonWidget<Boolean> randomizeResponsesBtn = CyclingButtonWidget.onOffBuilder(t.randomize)
                    .build(140, this.height - 26, 180, 20, Text.literal("Random responses"), (btn, v) -> {
                        TriggerConfig tt = trigger();
                        if (tt != null) tt.randomize = v;
                        ConfigStore.save();
                    });
            addDrawableChild(randomizeResponsesBtn);

            addRespBtn = ButtonWidget.builder(Text.literal("Add response"), b -> {
                        TriggerConfig tt = trigger();
                        if (tt == null) return;
                        if (tt.responses == null) tt.responses = new ArrayList<>();
                        int newIndex = tt.responses.size();
                        tt.responses.add("");
                        ConfigStore.save();
                        rebuildResponses();
                        pendingFocusRespIndex = newIndex;
                    })
                    .dimensions(10, this.height - 26, 120, 20)
                    .build();
            addDrawableChild(addRespBtn);

            saveBtn = ButtonWidget.builder(Text.literal("Done"), b -> close())
                    .dimensions(this.width - 110, this.height - 26, 100, 20)
                    .build();
            addDrawableChild(saveBtn);

            rebuildResponses();
            clampRespScroll();
            updateResponseRowPositions();
        }

        @Override
        public void tick() {
            super.tick();
            if (pendingFocusRespIndex != -1) {
                int idx = pendingFocusRespIndex;
                pendingFocusRespIndex = -1;
                focusResponse(idx);
            }
        }

        private void focusResponse(int respIndex) {
            if (respIndex < 0 || respIndex >= responseRows.size()) return;

            int listTop = TOP_Y + 28 + 30 + 24 + 34 + 10;
            int listBottom = this.height - 34;
            int viewH = Math.max(0, listBottom - listTop);

            int targetY = respIndex * RESP_ROW_H;
            int desired = Math.max(0, targetY - Math.max(0, viewH - RESP_ROW_H));
            respScrollPx = desired;

            clampRespScroll();
            updateResponseRowPositions();

            ResponseRow row = responseRows.get(respIndex);
            row.field.setEditable(true);
            row.field.setVisible(true);
            setFocused(row.field);
            row.field.setFocused(true);
            row.field.setCursorToEnd(true);
        }

        private void rebuildResponses() {
            for (ResponseRow row : responseRows) {
                remove(row.field);
                remove(row.deleteBtn);
            }
            responseRows.clear();

            TriggerConfig t = trigger();
            if (t == null) return;
            if (t.responses == null) t.responses = new ArrayList<>();
            if (t.responses.isEmpty()) t.responses.add("");

            for (int i = 0; i < t.responses.size(); i++) {
                ResponseRow row = new ResponseRow(i);
                responseRows.add(row);
                addDrawableChild(row.field);
                addDrawableChild(row.deleteBtn);
            }

            clampRespScroll();
            updateResponseRowPositions();
        }

        private void clampRespScroll() {
            int listTop = TOP_Y + 28 + 30 + 24 + 34 + 10;
            int listBottom = this.height - 34;
            int viewH = Math.max(0, listBottom - listTop);

            int contentH = responseRows.size() * RESP_ROW_H;
            int maxScroll = Math.max(0, contentH - viewH);

            if (respScrollPx < 0) respScrollPx = 0;
            if (respScrollPx > maxScroll) respScrollPx = maxScroll;
        }

        private void updateResponseRowPositions() {
            int listTop = TOP_Y + 28 + 30 + 24 + 34 + 10;
            int listBottom = this.height - 34;
            int viewH = Math.max(0, listBottom - listTop);

            int left = 10;
            int right = this.width - 10;

            for (int i = 0; i < responseRows.size(); i++) {
                ResponseRow row = responseRows.get(i);
                int y = listTop + i * RESP_ROW_H - respScrollPx;

                boolean visible = y + RESP_ROW_H > listTop && y < listTop + viewH;

                row.visible = visible;

                row.field.setX(left);
                row.field.setY(y + 2);
                row.field.setWidth(Math.max(40, (right - left) - 28));

                row.deleteBtn.setX(right - 20);
                row.deleteBtn.setY(y + 2);

                row.field.setVisible(visible);
                row.field.setEditable(visible);
                row.deleteBtn.visible = visible;
                row.deleteBtn.active = visible;
            }
        }

        private void deleteResponse(int respIndex) {
            TriggerConfig t = trigger();
            if (t == null || t.responses == null) return;
            if (respIndex < 0 || respIndex >= t.responses.size()) return;

            t.responses.remove(respIndex);
            if (t.responses.isEmpty()) t.responses.add("");

            ConfigStore.save();
            rebuildResponses();

            int next = Math.min(respIndex, t.responses.size() - 1);
            pendingFocusRespIndex = next;
        }

        private void setResponse(int respIndex, String value) {
            TriggerConfig t = trigger();
            if (t == null || t.responses == null) return;
            if (respIndex < 0 || respIndex >= t.responses.size()) return;

            String v = value == null ? "" : value;
            t.responses.set(respIndex, v);
            ConfigStore.save();
        }

        @Override
        public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
            int listTop = TOP_Y + 28 + 30 + 24 + 34 + 10;
            int listBottom = this.height - 34;

            if (mouseY >= listTop && mouseY <= listBottom) {
                respScrollPx -= (int) (verticalAmount * 18);
                clampRespScroll();
                updateResponseRowPositions();
                return true;
            }
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }

        @Override
        public void close() {
            TriggerConfig t = trigger();
            if (t != null && (t.match == null || t.match.trim().isEmpty())
                    && (t.responses == null || t.responses.stream().allMatch(response -> response == null || response.trim().isEmpty()))) {
                ConfigStore.CONFIG.triggers.remove(index);
            }
            ConfigStore.save();
            MinecraftClient.getInstance().setScreen(parent);
            parent.onTriggerEdited();
        }

        @Override
        public void renderBackground(DrawContext context, int mouseX, int mouseY, float delta) {
            super.renderBackground(context, mouseX, mouseY, delta);

            int listTop = TOP_Y + 28 + 30 + 24 + 34 + 10;
            int listBottom = this.height - 34;

            context.fill(8, listTop - 2, this.width - 8, listBottom, 0x55000000);
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);

            context.drawCenteredTextWithShadow(textRenderer, this.title, this.width / 2, 6, 0xFFFFFFFF);

            int listTop = TOP_Y + 28 + 30 + 24 + 34 + 10;
            context.drawTextWithShadow(textRenderer, Text.literal("Responses"), 10, listTop - 12, 0xFFA0A0A0);
        }

        private final class ResponseRow {
            final int index;
            final TextFieldWidget field;
            final ButtonWidget deleteBtn;
            boolean visible = true;

            ResponseRow(int index) {
                this.index = index;

                TriggerConfig t = trigger();
                String value = "";
                if (t != null && t.responses != null && index >= 0 && index < t.responses.size()) {
                    String s = t.responses.get(index);
                    if (s != null) value = s;
                }

                field = new TextFieldWidget(textRenderer, 0, 0, 200, 20, Text.literal(""));
                field.setMaxLength(256);
                field.setText(value);
                field.setChangedListener(v -> setResponse(this.index, v));

                deleteBtn = ButtonWidget.builder(Text.literal("✖"), b -> deleteResponse(this.index))
                        .dimensions(0, 0, 20, 20)
                        .build();
            }
        }

        static final class DelaySlider extends SliderWidget {
            private final String label;
            private final java.util.function.IntConsumer onChange;

            DelaySlider(int x, int y, int width, int height, String label, int initialMs, java.util.function.IntConsumer onChange) {
                super(x, y, width, height, Text.literal(""), msToValue(initialMs));
                this.label = label;
                this.onChange = onChange;
                updateMessage();
            }

            void sync(int ms) {
                this.value = msToValue(ms);
                updateMessage();
            }

            @Override
            protected void updateMessage() {
                int ms = valueToMs(this.value);
                setMessage(Text.literal(label + ": " + ms + " ms"));
            }

            @Override
            protected void applyValue() {
                int ms = valueToMs(this.value);
                onChange.accept(ms);
            }

            private static double msToValue(int ms) {
                int clamped = clamp(ms, 0, 5000);
                return clamped / 5000.0;
            }

            private static int valueToMs(double v) {
                int ms = (int) Math.round(v * 5000.0);
                return clamp(ms, 0, 5000);
            }

            private static int clamp(int v, int min, int max) {
                if (v < min) return min;
                if (v > max) return max;
                return v;
            }
        }
    }
}
