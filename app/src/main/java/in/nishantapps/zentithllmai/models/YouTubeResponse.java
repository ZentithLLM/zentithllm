package in.nishantapps.zentithllmai.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class YouTubeResponse {
    @SerializedName("results")
    private List<YouTubeVideo> results;

    public List<YouTubeVideo> getResults() {
        return results;
    }
}
