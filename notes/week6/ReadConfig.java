package week6;

import org.apache.log4j.Logger;
import org.apache.log4j.Level;
import org.apache.log4j.LogManager;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class ReadConfig {

    private static final Logger LOGGER = Logger.getLogger(ReadConfig.class);

    private static final String DEFAULT_CONFIG_PATH = "adf-sample-agent-java/config/module.cfg";

    public static void main(String[] args) {
        String configPath = (args != null && args.length > 0) ? args[0] : DEFAULT_CONFIG_PATH;
        ReadConfig reader = new ReadConfig();
        Map<String, String> configMap = reader.loadAndParse(configPath);

        if (configMap != null && !configMap.isEmpty()) {
            LOGGER.info("==== 配置项 → 值 ====");
            for (Map.Entry<String, String> entry : configMap.entrySet()) {
                System.out.println(entry.getKey() + " → " + entry.getValue());
                LOGGER.info(entry.getKey() + " → " + entry.getValue());
            }
            LOGGER.info("配置解析完成，共 " + configMap.size() + " 项");
        } else {
            LOGGER.warn("配置为空或解析失败，请检查配置文件内容");
        }
    }

    public Map<String, String> loadAndParse(String configPath) {
        Objects.requireNonNull(configPath, "配置文件路径不能为 null");

        LOGGER.info("开始读取配置文件: " + configPath);

        Map<String, String> result = new LinkedHashMap<>();
        Path path = Paths.get(configPath);

        if (!path.toFile().exists()) {
            LOGGER.error("配置文件不存在: " + configPath);
            throw new ConfigNotFoundException("配置文件不存在: " + configPath);
        }

        try (BufferedReader reader = new BufferedReader(new FileReader(configPath))) {
            String line;
            int lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                LOGGER.debug("第 " + lineNo + " 行原始内容: " + line);

                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#") || trimmed.startsWith("//")) {
                    LOGGER.debug("跳过注释/空行: " + lineNo);
                    continue;
                }

                int eqIdx = trimmed.indexOf('=');
                if (eqIdx <= 0) {
                    LOGGER.warn("第 " + lineNo + " 行格式不规范（缺少 = 或 key 为空），跳过: " + line);
                    continue;
                }
                String key = trimmed.substring(0, eqIdx).trim();
                String value = trimmed.substring(eqIdx + 1).trim();
                result.put(key, value);
                LOGGER.debug("解析成功: " + key + " → " + value);
            }
            LOGGER.info("文件读取与解析完成");
        } catch (IOException e) {
            LOGGER.error("读取配置文件发生 I/O 错误: " + e.getMessage(), e);
            return null;
        } catch (ConfigNotFoundException e) {
            LOGGER.error(e.getMessage(), e);
            return null;
        } finally {
            LOGGER.info("loadAndParse 方法结束");
        }
        return result;
    }

    public static class ConfigNotFoundException extends RuntimeException {
        public ConfigNotFoundException(String message) {
            super(message);
        }
    }
}