package com.example.userfinder;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.network.MultiplayerServerListPinger;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.List;

public class FinderScreen extends Screen {
    private static final long PENDING = -2L;
    private static final long TIMEOUT_MS = 10_000L;

    private TextFieldWidget nameField;
    private MultiplayerServerListPinger pinger = new MultiplayerServerListPinger();
    private final List<ServerInfo> entries = new ArrayList<>();
    private String target = "";
    private boolean searched = false;
    private long startedAt = 0L;

    public FinderScreen() {
        super(Text.literal("유저 찾기"));
    }

    @Override
    protected void init() {
        String prev = nameField != null ? nameField.getText() : "";
        int cx = width / 2;

        nameField = new TextFieldWidget(textRenderer, cx - 100, 40, 200, 20, Text.literal("닉네임"));
        nameField.setMaxLength(16);
        nameField.setSuggestion("유저 닉네임 입력");
        nameField.setChangedListener(s -> nameField.setSuggestion(s.isEmpty() ? "유저 닉네임 입력" : ""));
        nameField.setText(prev);
        addDrawableChild(nameField);
        setInitialFocus(nameField);

        addDrawableChild(ButtonWidget.builder(Text.literal("검색"), b -> search())
                .dimensions(cx - 50, 66, 100, 20).build());
    }

    private void search() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) return;

        pinger.cancel();
        pinger = new MultiplayerServerListPinger();
        entries.clear();
        target = name;
        searched = true;
        startedAt = Util.getMeasuringTimeMs();

        for (String addr : ServerListConfig.load()) {
            ServerInfo info = new ServerInfo(addr, addr, false);
            entries.add(info);
            try {
                pinger.add(info, () -> {});
            } catch (UnknownHostException e) {
                info.ping = -1L; // 주소를 못 찾음 → 실패로 처리
            }
        }
    }

    @Override
    public void tick() {
        pinger.tick(); // 핑 응답 처리를 위해 매 틱 호출 필요
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) && nameField.isFocused()) {
            search();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        pinger.cancel();
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        int cx = width / 2;
        context.drawCenteredTextWithShadow(textRenderer, title, cx, 20, 0xFFFFFF);
        super.render(context, mouseX, mouseY, delta);

        int y = 100;
        if (!searched) return;

        if (entries.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer,
                    "서버 목록이 비어 있어요. config/userfinder_servers.txt 에 주소를 추가하세요.", cx, y, 0xFF5555);
            return;
        }

        List<String> found = new ArrayList<>();
        int done = 0;
        int truncated = 0;
        for (ServerInfo e : entries) {
            if (e.ping != PENDING) done++;
            boolean hit = false;
            boolean cut = false;
            List<Text> sample = e.playerListSummary; // 응답이 오면 통째로 교체되는 리스트
            for (Text t : sample) {
                if (t.getContent() instanceof TranslatableTextContent) {
                    cut = true; // "...외 N명" 줄 = 샘플이 잘렸다는 뜻
                } else if (t.getString().equalsIgnoreCase(target)) {
                    hit = true;
                }
            }
            if (hit) found.add(e.address);
            else if (cut) truncated++;
        }

        boolean finished = done == entries.size() || Util.getMeasuringTimeMs() - startedAt > TIMEOUT_MS;
        if (!finished) {
            context.drawCenteredTextWithShadow(textRenderer,
                    "검색 중... (" + done + "/" + entries.size() + ")", cx, y, 0xAAAAAA);
            y += 14;
        }

        for (String addr : found) {
            context.drawCenteredTextWithShadow(textRenderer, "[발견] " + addr, cx, y, 0x55FF55);
            y += 12;
        }

        if (finished) {
            if (found.isEmpty()) {
                context.drawCenteredTextWithShadow(textRenderer,
                        "'" + target + "' 님을 찾지 못했어요.", cx, y, 0xFFAA00);
                y += 12;
            }
            if (truncated > 0) {
                context.drawCenteredTextWithShadow(textRenderer,
                        "※ " + truncated + "개 서버는 접속자가 많아 일부만 보여서 확인할 수 없어요.", cx, y + 6, 0x888888);
            }
        }
    }
}
