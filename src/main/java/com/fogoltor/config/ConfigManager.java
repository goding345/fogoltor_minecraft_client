package com.fogoltor.config;

import com.fogoltor.FogoltorMod;
import com.fogoltor.core.Fogoltor;
import com.fogoltor.module.Module;
import com.fogoltor.module.ModuleManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Зберігає та завантажує конфігурації (.minecraft/fogoltor/configs/*.json). */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String EXTENSION = ".json";

    private final File root;
    private final File dir;

    public ConfigManager(File gameDir) {
        this.root = new File(gameDir, "fogoltor");
        this.dir = new File(root, "configs");
        if (!dir.isDirectory() && !dir.mkdirs()) {
            FogoltorMod.LOGGER.warn("Cannot create config directory {}", dir);
        }
    }

    public File getRoot() {
        return root;
    }

    public static String sanitize(String name) {
        return name == null ? "" : name.replaceAll("[^A-Za-z0-9_-]", "");
    }

    public boolean save(String name, ModuleManager modules) {
        String safe = sanitize(name);
        if (safe.isEmpty()) {
            return false;
        }
        JsonObject rootObject = new JsonObject();
        rootObject.addProperty("client", Fogoltor.NAME);
        rootObject.addProperty("version", Fogoltor.VERSION);
        JsonObject moduleObject = new JsonObject();
        for (Module module : modules.getAll()) {
            moduleObject.add(module.getName(), module.toJson());
        }
        rootObject.add("modules", moduleObject);
        return writeJson(new File(dir, safe + EXTENSION), rootObject);
    }

    public boolean load(String name, ModuleManager modules) {
        JsonObject rootObject = readJson(new File(dir, sanitize(name) + EXTENSION));
        if (rootObject == null || !rootObject.has("modules") || !rootObject.get("modules").isJsonObject()) {
            return false;
        }
        JsonObject moduleObject = rootObject.getAsJsonObject("modules");
        for (Module module : modules.getAll()) {
            if (moduleObject.has(module.getName()) && moduleObject.get(module.getName()).isJsonObject()) {
                module.fromJson(moduleObject.getAsJsonObject(module.getName()));
            }
        }
        return true;
    }

    public boolean delete(String name) {
        File file = new File(dir, sanitize(name) + EXTENSION);
        return file.isFile() && file.delete();
    }

    public List<String> list() {
        File[] files = dir.listFiles(new FilenameFilter() {
            @Override
            public boolean accept(File directory, String fileName) {
                return fileName.endsWith(EXTENSION);
            }
        });
        List<String> names = new ArrayList<String>();
        if (files != null) {
            for (File file : files) {
                String fileName = file.getName();
                names.add(fileName.substring(0, fileName.length() - EXTENSION.length()));
            }
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    public static JsonObject readJson(File file) {
        if (!file.isFile()) {
            return null;
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            JsonElement element = new JsonParser().parse(reader);
            return element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (IOException | RuntimeException ex) {
            FogoltorMod.LOGGER.warn("Cannot read {}: {}", file, ex.toString());
            return null;
        }
    }

    public static boolean writeJson(File file, JsonObject object) {
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            return false;
        }
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            GSON.toJson(object, writer);
            return true;
        } catch (IOException | RuntimeException ex) {
            FogoltorMod.LOGGER.warn("Cannot write {}: {}", file, ex.toString());
            return false;
        }
    }
}
