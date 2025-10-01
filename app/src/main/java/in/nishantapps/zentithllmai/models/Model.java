package in.nishantapps.zentithllmai.models;

public class Model {
    private String modelImage, modelName, modelCompany, modelSize, modelDownloadUrl;
    Boolean isDownloaded = false;
    Boolean isDownloading = false;
    int downloadProgress = 0;

    public Model(String modelImage, String modelName, String modelCompany, String modelSize, String modelDownloadUrl, Boolean isDownloaded) {
        this.modelImage = modelImage;
        this.modelName = modelName;
        this.modelCompany = modelCompany;
        this.modelSize = modelSize;
        this.modelDownloadUrl = modelDownloadUrl;
        this.isDownloaded = isDownloaded;
    }
    public Model(){}

    public String getModelImage() {
        return modelImage;
    }

    public void setModelImage(String modelImage) {
        this.modelImage = modelImage;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public String getModelCompany() {
        return modelCompany;
    }

    public void setModelCompany(String modelCompany) {
        this.modelCompany = modelCompany;
    }

    public String getModelSize() {
        return modelSize;
    }

    public void setModelSize(String modelSize) {
        this.modelSize = modelSize;
    }

    public String getModelDownloadUrl() {
        return modelDownloadUrl;
    }

    public void setModelDownloadUrl(String modelDownloadUrl) {
        this.modelDownloadUrl = modelDownloadUrl;
    }
    public Boolean getIsDownloaded() {
        return isDownloaded;
    }
    public void setIsDownloaded(Boolean downloaded) {
        isDownloaded = downloaded;
    }
    public Boolean getIsDownloading() {
        return isDownloading;
    }
    public void setIsDownloading(Boolean downloading) {
        isDownloading = downloading;
    }
    public int getDownloadProgress() {
        return downloadProgress;
    }
    public void setDownloadProgress(int progress) {
        downloadProgress = progress;
    }
}

