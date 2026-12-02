package com.example.userfinder;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** config/userfinder_servers.txt 에서 검색할 서버 주소 목록을 읽는다. 한 줄에 하나, #은 주석. */
public final class ServerListConfig {
    private ServerListConfig() {}

    public static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("userfinder_servers.txt");
    }

    public static List<String> load() {
        Path file = file();
        List<String> out = new ArrayList<>();
        try {
            if (!Files.exists(file)) {
                Files.writeString(file,
                        "# 검색할 서버 주소를 한 줄에 하나씩 적으세요. (#으로 시작하면 주석)\n"
                      + "# 예시:\n"
                      + "# play.example.com\n"
                      + "# example.net:25566\n",
                        StandardCharsets.UTF_8);
            }
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                line = line.trim();
                if (!line.isEmpty() && !line.startsWith("#")) out.add(line);
            }
        } catch (IOException ignored) {
        }
        return out;
    }
}
