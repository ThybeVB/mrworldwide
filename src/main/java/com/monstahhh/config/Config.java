package com.monstahhh.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class Config {

    /** Name of the external config file, resolved against the working directory. */
    private static final String CONFIG_FILE = "config.yml";

    /** Bundled template used to seed a fresh config on first run. */
    private static final String TEMPLATE_RESOURCE = "config.example.yml";

    /** Loaded once and reused for the lifetime of the process. */
    private static volatile Config cached;

    private boolean debug;
    private String token;
    private String weatherToken;
    private String currencyToken;
    private String apiToken;
    private String dblToken;
    private String serverToken;

    public Config() {
    }

    public Config(boolean debug, String token, String weatherToken, String currencyToken, String apiToken, String dblToken, String serverToken) {
        this.debug = debug;
        this.token = token;
        this.weatherToken = weatherToken;
        this.currencyToken = currencyToken;
        this.apiToken = apiToken;
        this.dblToken = dblToken;
        this.serverToken = serverToken;
    }

    public boolean isDebug() {
        return debug;
    }

    public String getToken() {
        return this.token;
    }

    public String getWeatherToken() {
        return weatherToken;
    }

    public String getCurrencyToken() {
        return currencyToken;
    }

    public String getApiToken() {
        return apiToken;
    }

    public String getDblToken() {
        return dblToken;
    }

    public String getServerToken() {
        return serverToken;
    }

    public synchronized Config read() throws IOException {
        if (cached != null)
            return cached;

        File configFile = new File(CONFIG_FILE);

        if (!configFile.exists()) {
            createTemplate(configFile);
            throw new IOException("No " + CONFIG_FILE + " found. A template was created at "
                    + configFile.getAbsolutePath() + " - fill in your tokens and start the bot again.");
        }

        ObjectMapper om = new ObjectMapper(new YAMLFactory());
        cached = om.readValue(configFile, Config.class);

        return cached;
    }

    private void createTemplate(File target) throws IOException {
        try (InputStream template = getClass().getClassLoader().getResourceAsStream(TEMPLATE_RESOURCE)) {
            if (template == null)
                throw new IOException("Bundled " + TEMPLATE_RESOURCE + " is missing from the jar.");

            Files.copy(template, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

}
