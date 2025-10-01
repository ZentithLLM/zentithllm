package in.nishantapps.zentithllmai.models;

public class Language {
    private String languageName;
    private String languageCode;
    private int flagIcon;
    private String flagUrl;
    private boolean isDownloaded;
    private boolean isDownloading;
    private int downloadProgress;

    public Language() {}

    public Language(String languageName, String languageCode, int flagIcon, boolean isDownloaded, boolean isDownloading) {
        this.languageName = languageName;
        this.languageCode = languageCode;
        this.flagIcon = flagIcon;
        this.flagUrl = null;
        this.isDownloaded = isDownloaded;
        this.isDownloading = isDownloading;
        this.downloadProgress = 0;
    }

    public Language(String languageName, String languageCode, String flagUrl, boolean isDownloaded, boolean isDownloading) {
        this.languageName = languageName;
        this.languageCode = languageCode;
        this.flagIcon = 0;
        this.flagUrl = flagUrl;
        this.isDownloaded = isDownloaded;
        this.isDownloading = isDownloading;
        this.downloadProgress = 0;
    }

    public String getLanguageName() {
        return languageName;
    }

    public void setLanguageName(String languageName) {
        this.languageName = languageName;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public void setLanguageCode(String languageCode) {
        this.languageCode = languageCode;
    }

    public int getFlagIcon() {
        return flagIcon;
    }

    public void setFlagIcon(int flagIcon) {
        this.flagIcon = flagIcon;
    }

    public String getFlagUrl() {
        return flagUrl;
    }

    public void setFlagUrl(String flagUrl) {
        this.flagUrl = flagUrl;
    }

    public boolean isDownloaded() {
        return isDownloaded;
    }

    public void setDownloaded(boolean downloaded) {
        isDownloaded = downloaded;
    }

    public boolean isDownloading() {
        return isDownloading;
    }

    public void setDownloading(boolean downloading) {
        isDownloading = downloading;
    }

    public int getDownloadProgress() {
        return downloadProgress;
    }

    public void setDownloadProgress(int downloadProgress) {
        this.downloadProgress = downloadProgress;
    }
}