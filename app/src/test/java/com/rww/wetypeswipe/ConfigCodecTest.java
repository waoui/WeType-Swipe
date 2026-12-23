package com.rww.wetypeswipe;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;

import android.content.SharedPreferences;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public final class ConfigCodecTest {
    @Test public void allFieldsRoundTripThroughOneCodec() {
        Config source = new Config();
        int index = 0;
        for (int action : ActionRegistry.qwertyActions()) {
            ActionRegistry.setKey(source, action, String.valueOf((char) ('a' + index++)));
        }
        source.disabledKeys = "yz";
        source.thresholdDp = 23;
        source.t9ThresholdDp = 37;
        source.vibration = false;
        source.showKeyLabels = false;
        source.showTriggerHint = true;
        source.revision = 81;
        source.qwertyLabels[0] = "标签";
        source.qwertyTexts[1] = "固定文本🙂";
        source.t9Actions[2] = Config.ACTION_OPEN_CLIPBOARD;
        source.t9Labels[2] = "剪贴";
        source.t9Texts[3] = "T9文本";
        source.upQwertyActions['z' - 'a'] = Config.ACTION_INSERT_TEXT;
        source.upQwertyTexts['z' - 'a'] = "上滑输入🙂";
        source.upQwertyLabels['z' - 'a'] = "上文";
        source.upT9Actions[3] = Config.ACTION_OPEN_CLIPBOARD;
        source.upT9Labels[3] = "上剪";
        source.upT9Texts[4] = "另一个文本";
        source.rebuildActionMap();

        MapStore store = new MapStore();
        ConfigCodec.write(store, source);
        Config restored = ConfigCodec.read(store);

        for (int action : ActionRegistry.qwertyActions()) {
            assertEquals(ActionRegistry.keyFor(source, action), ActionRegistry.keyFor(restored, action));
        }
        assertEquals("yz", restored.disabledKeys);
        assertEquals(23, restored.thresholdDp);
        assertEquals(37, restored.t9ThresholdDp);
        assertEquals(false, restored.vibration);
        assertEquals(false, restored.showKeyLabels);
        assertEquals(true, restored.showTriggerHint);
        assertEquals(81, restored.revision);
        assertEquals("标签", restored.qwertyLabels[0]);
        assertEquals("固定文本🙂", restored.qwertyTexts[1]);
        assertEquals(Config.ACTION_OPEN_CLIPBOARD, restored.t9Actions[2]);
        assertEquals("剪贴", restored.t9Labels[2]);
        assertEquals("T9文本", restored.t9Texts[3]);
        assertEquals(Config.ACTION_INSERT_TEXT, restored.actionForUp("z", false));
        assertEquals("上滑输入🙂", restored.textFor("z", false, true));
        assertEquals("上文", restored.upQwertyLabels['z' - 'a']);
        assertEquals(Config.ACTION_OPEN_CLIPBOARD, restored.actionForUp("3", true));
        assertEquals("上剪", restored.upT9Labels[3]);
        assertEquals("另一个文本", restored.upT9Texts[4]);
    }

    @Test public void copyIsDeepEnoughForMutableArrays() {
        Config source = new Config();
        source.qwertyLabels[0] = "原值";
        source.t9Texts[2] = "原文本";
        source.upQwertyActions[0] = Config.ACTION_COPY;
        source.upQwertyTexts[0] = "上滑旧文本";
        source.upT9Labels[2] = "上滑旧标签";
        Config copy = ConfigCodec.copyOf(source);
        assertNotSame(source, copy);
        copy.qwertyLabels[0] = "变化";
        copy.t9Texts[2] = "变化";
        copy.upQwertyActions[0] = Config.ACTION_PASTE;
        copy.upQwertyTexts[0] = "变化";
        copy.upT9Labels[2] = "变化";
        assertEquals("原值", source.qwertyLabels[0]);
        assertEquals("原文本", source.t9Texts[2]);
        assertEquals(Config.ACTION_COPY, source.upQwertyActions[0]);
        assertEquals("上滑旧文本", source.upQwertyTexts[0]);
        assertEquals("上滑旧标签", source.upT9Labels[2]);
    }

    @Test public void legacyPreferencesWithoutUpFieldsStayDownwardOnly() {
        Config legacy = new Config();
        legacy.rebuildActionMap();
        MapStore store = new MapStore();
        ConfigCodec.write(store, legacy);
        for (char key = 'a'; key <= 'z'; key++) {
            store.values.remove(Config.upQwertyActionPrefKey(key));
            store.values.remove(Config.upQwertyTextPrefKey(key));
            store.values.remove(Config.upQwertyLabelPrefKey(key));
        }
        for (int digit = 2; digit <= 9; digit++) {
            store.values.remove(Config.upT9ActionPrefKey(digit));
            store.values.remove(Config.upT9TextPrefKey(digit));
            store.values.remove(Config.upT9LabelPrefKey(digit));
        }
        Config restored = ConfigCodec.read(store);
        assertEquals(Config.ACTION_SELECT_ALL, restored.actionFor("z", false));
        assertEquals(Config.ACTION_NONE, restored.actionForUp("z", false));
        assertEquals(Config.ACTION_NONE, restored.actionForUp("2", true));
    }

    @Test public void upwardOnlyBindingsAreActiveAndKeepDirectionsSeparate() {
        Config c = new Config();
        // Clear old default downward actions.
        for (int action : ActionRegistry.qwertyActions()) ActionRegistry.setKey(c, action, "");
        c.upQwertyActions['q' - 'a'] = Config.ACTION_COPY;
        c.upT9Actions[2] = Config.ACTION_INSERT_TEXT;
        c.upT9Texts[2] = "独立上滑";
        c.rebuildActionMap();
        assertEquals(true, c.hasAnyBinding());
        assertEquals(Config.ACTION_COPY, c.actionForUp("q", false));
        assertEquals(Config.ACTION_NONE, c.actionFor("q", false));
        assertEquals(Config.ACTION_INSERT_TEXT, c.actionForUp("2", true));
        assertEquals("独立上滑", c.textFor("2", true, true));
        assertEquals("", c.textFor("2", true, false));
        assertEquals(Config.ACTION_NONE, c.actionForUp("1", true));
        c.upT9Texts[2] = "";
        assertEquals(Config.ACTION_NONE, c.actionForUp("2", true));
    }

    @Test public void coldStartPreservesNewlinesAcrossLayoutsAndDirections() {
        Config c = new Config();
        String multiline = "中😀%0A%0D%25\\n\r\n    \n";
        String longText = new String(new char[999]).replace('\0', '字') + "\n";
        c.qwertyTexts['m' - 'a'] = "\n";
        c.upQwertyTexts[0] = multiline;
        c.upQwertyActions[0] = Config.ACTION_INSERT_TEXT;
        c.t9Texts[2] = longText;
        c.t9Actions[2] = Config.ACTION_INSERT_TEXT;
        c.upT9Texts[9] = "  \r";
        c.upT9Actions[9] = Config.ACTION_INSERT_TEXT;
        Map<String, Object> disk = new HashMap<>();
        for (int round = 0; round < 2; round++) {
            ConfigCodec.writeToPreferences(preferenceView(SharedPreferences.Editor.class, disk), c);
            for (Object value : disk.values()) {
                if (value instanceof String) {
                    assertEquals(-1, ((String) value).indexOf('\n'));
                    assertEquals(-1, ((String) value).indexOf('\r'));
                }
            }
            c = ConfigCodec.fromPreferences(preferenceView(SharedPreferences.class, disk));
            String backup = ConfigBackup.exportText(c);
            assertEquals(true, backup.contains("qwerty_text_m=\\n\n"));
            c = ConfigBackup.importText(backup);
            assertEquals("\n", c.qwertyTexts['m' - 'a']);
            assertEquals(multiline, c.upQwertyTexts[0]);
            assertEquals(longText, c.t9Texts[2]);
            assertEquals("  \r", c.upT9Texts[9]);
        }
    }

    @Test public void legacyPrefixAndIntentionalIndentationStayLiteral() {
        Map<String, Object> disk = new HashMap<>();
        disk.put("qwerty_text_m", "wt1:%0A");
        disk.put("up_t9_text_9", "\n    ");
        disk.put("t9_text_2", "100%0D");
        SharedPreferences prefs = preferenceView(SharedPreferences.class, disk);
        Config legacy = ConfigCodec.fromPreferences(prefs);
        assertEquals("wt1:%0A", legacy.qwertyTexts['m' - 'a']);
        ConfigCodec.writeToPreferences(preferenceView(SharedPreferences.Editor.class, disk), legacy);
        assertEquals("100%0D", disk.get("t9_text_2"));
        Config restored = ConfigCodec.fromPreferences(prefs);
        assertEquals("wt1:%0A", restored.qwertyTexts['m' - 'a']);
        assertEquals("\n    ", restored.upT9Texts[9]);
    }

    // Exercise the real Android adapters in JVM tests without a device or Android runtime.
    private static <T> T preferenceView(Class<T> type, Map<String, Object> disk) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getAll": return new HashMap<>(disk);
                        case "getString":
                        case "getBoolean":
                        case "getInt": return disk.getOrDefault(args[0], args[1]);
                        case "putString":
                        case "putBoolean":
                        case "putInt":
                            disk.put((String) args[0], args[1]);
                            return proxy;
                        default: throw new AssertionError(method.getName());
                    }
                }));
    }

    private static final class MapStore implements ConfigCodec.Reader, ConfigCodec.Writer {
        private final Map<String, Object> values = new HashMap<>();
        @Override public String getString(String key, String fallback) {
            Object value = values.get(key); return value instanceof String ? (String) value : fallback;
        }
        @Override public int getInt(String key, int fallback) {
            Object value = values.get(key); return value instanceof Integer ? (Integer) value : fallback;
        }
        @Override public boolean getBoolean(String key, boolean fallback) {
            Object value = values.get(key); return value instanceof Boolean ? (Boolean) value : fallback;
        }
        @Override public void putString(String key, String value) { values.put(key, value); }
        @Override public void putInt(String key, int value) { values.put(key, value); }
        @Override public void putBoolean(String key, boolean value) { values.put(key, value); }
    }
}
