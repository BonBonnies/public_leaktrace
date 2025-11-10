package dev.leaktrace.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("leaktrace")
public class LeaktraceProperties {
    /**
     * Root dir for all leaktrace files.
     */
    private String home;
    private String keysDir;
    private String receiptsFile;
    private String adminKey;
    private String demoBaseUrl;
    private int watermarkVersion = 1;

    public String getHome() { return home; }
    public void setHome(String home) { this.home = home; }

    public String getKeysDir() { return keysDir; }
    public void setKeysDir(String keysDir) { this.keysDir = keysDir; }

    public String getReceiptsFile() { return receiptsFile; }
    public void setReceiptsFile(String receiptsFile) { this.receiptsFile = receiptsFile; }

    public String getAdminKey() { return adminKey; }
    public void setAdminKey(String adminKey) { this.adminKey = adminKey; }

    public String getDemoBaseUrl() { return demoBaseUrl; }
    public void setDemoBaseUrl(String demoBaseUrl) { this.demoBaseUrl = demoBaseUrl; }

    public int getWatermarkVersion() { return watermarkVersion; }
    public void setWatermarkVersion(int watermarkVersion) { this.watermarkVersion = watermarkVersion; }
}
