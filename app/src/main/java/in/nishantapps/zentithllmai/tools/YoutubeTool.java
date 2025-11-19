package in.nishantapps.zentithllmai.tools;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class YoutubeTool {

    // Video model
    public static class Video {
        public String title;
        public String link;
        public String thumbnail;
        public String author;
        public String duration; // e.g., 12:34

        public Video(String title, String link, String thumbnail, String author, String duration) {
            this.title = title;
            this.link = link;
            this.thumbnail = thumbnail;
            this.author = author;
            this.duration = duration;
        }
    }

    // Unofficial YouTube search (no API key)
    public static List<Video> search(String query) {
        List<Video> results = new ArrayList<>();
        try {
            String url = "https://www.youtube.com/results?search_query=" + query.replace(" ", "+");
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/58.0.3029.110 Safari/537.3")
                    .get();

            // Extract ytInitialData JSON
            Elements scripts = doc.select("script");
            String ytInitialData = null;
            for (Element script : scripts) {
                if (script.html().contains("var ytInitialData")) {
                    ytInitialData = script.html();
                    ytInitialData = ytInitialData.substring(
                            ytInitialData.indexOf("{"),
                            ytInitialData.lastIndexOf("}") + 1
                    );
                    break;
                }
            }

            if (ytInitialData != null) {
                JSONObject json = new JSONObject(ytInitialData);
                JSONObject contents = json.getJSONObject("contents")
                        .getJSONObject("twoColumnSearchResultsRenderer")
                        .getJSONObject("primaryContents")
                        .getJSONObject("sectionListRenderer")
                        .getJSONArray("contents")
                        .getJSONObject(0)
                        .getJSONObject("itemSectionRenderer");

                JSONArray items = contents.getJSONArray("contents");
                for (int i = 0; i < items.length(); i++) {
                    JSONObject item = items.getJSONObject(i);
                    if (!item.has("videoRenderer")) continue;
                    JSONObject video = item.getJSONObject("videoRenderer");

                    String videoId = video.getString("videoId");
                    String title = video.getJSONObject("title").getJSONArray("runs").getJSONObject(0).getString("text");
                    String link = "https://www.youtube.com/watch?v=" + videoId;
                    String thumbnail = video.getJSONObject("thumbnail").getJSONArray("thumbnails")
                            .getJSONObject(0).getString("url");

                    String author = video.getJSONObject("ownerText").getJSONArray("runs")
                            .getJSONObject(0).getString("text");

                    String duration = video.has("lengthText") ?
                            video.getJSONObject("lengthText").getString("simpleText") : "N/A";

                    results.add(new Video(title, link, thumbnail, author, duration));
                }
            }

        } catch (IOException | org.json.JSONException e) {
            e.printStackTrace();
        }
        return results;
    }
}
