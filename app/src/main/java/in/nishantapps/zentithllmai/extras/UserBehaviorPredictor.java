package in.nishantapps.zentithllmai.extras;

import android.content.Context;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;

/**
 * Lightweight local predictor that records every user question to a local JSON file
 * and makes a simple prediction (top keyword/topic and naive mood) based on recent history.
 *
 * - All storage is local (files dir) and predictions are only logged via AppLogger.
 * - Runs IO/analysis on background executor provided by AppStartupInitializer.
 */
public class UserBehaviorPredictor {
    private static final String TAG = "UserBehaviorPredictor";
    private static final String FILE_NAME = "user_questions.json";
    private static final Object LOCK = new Object();
    private static File dataFile;
    private static JSONArray questionsArray = new JSONArray();
    private static boolean initialized = false;
    private static Context appContext;

    // Small stopword list for token filtering
    private static final Set<String> STOPWORDS = new HashSet<>(Arrays.asList(
            "a","about","above","after","again","against","all","am","an","and","any","are","aren't","as",
            "at","be","because","been","before","being","below","between","both","but","by","can","can't",
            "cannot","could","couldn't","did","didn't","do","does","doesn't","doing","don't","down","during",
            "each","few","for","from","further","had","hadn't","has","hasn't","have","haven't","having","he",
            "he'd","he'll","he's","her","here","here's","hers","herself","him","himself","his","how","how's",
            "i","i'd","i'll","i'm","i've","if","in","into","is","isn't","it","it's","its","itself","let's",
            "me","more","most","mustn't","my","myself","no","nor","not","of","off","on","once","only","or",
            "other","ought","our","ours","ourselves","out","over","own","same","shan't","she","she'd","she'll",
            "she's","should","shouldn't","so","some","such","than","that","that's","the","their","theirs",
            "them","themselves","then","there","there's","these","they","they'd","they'll","they're","they've",
            "this","those","through","to","too","under","until","up","very","was","wasn't","we","we'd","we'll",
            "we're","we've","were","weren't","what","what's","when","when's","where","where's","which","while",
            "who","who's","whom","why","why's","with","won't","would","wouldn't","you","you'd","you'll","you're",
            "you've","your","yours","yourself","yourselves","thee","thy","thou","shall","lest","upon","via",
            "amid","among","toward","towards","within","without","beside","besides","despite","throughout",
            "wherever","whenever","whatever","whoever","whose","each","either","neither","every","everybody",
            "everyone","everything","anybody","anyone","anything","somebody","someone","something","noone",
            "none","nothing","else","although","though","yet","till","until","unless","while","since","whereas",
            "therefore","thus","however","ok","okay","please","thanks","thankyou","hi","hello","hey","yo",
            "hmm","huh","oh","yeah","yep","nope","kinda","sorta","btw","idk","imo","lol","brb","omg"
    ));

    private static final Set<String> POSITIVE_WORDS = new HashSet<>(Arrays.asList(
            "good","great","awesome","amazing","fantastic","excellent","wonderful","nice","love","loved",
            "like","liked","happy","joy","joyful","yay","cool","superb","thanks","thank","grateful",
            "appreciate","brilliant","positive","best","perfect","beautiful","wow","lovely","cheerful",
            "smile","smiling","sweet","delightful","friendly","helpful","supportive","encouraging",
            "incredible","amused","pleased","glad","outstanding","super","fantabulous","splendid",
            "admirable","enjoy","enjoyed","peaceful","relaxed","calm","chill","success","succeed",
            "successful","win","winner","winning","progress","growth","awesome job","great work",
            "nice work","amazing job","bravo","congrats","congratulations","celebrate","celebration",
            "wonder","blessed","fortunate","hopeful","thankful","energetic","excited","exciting",
            "passionate","motivated","creative","productive","efficient","inspired","optimistic",
            "strong","resilient","vibrant","loving","caring","kind","generous","humble","loyal",
            "honest","fun","funny","humorous","bright","clever","smart","intelligent","genius",
            "innovative","inventive","resourceful","skilled","talented","fast","quick","coolest",
            "greatest","nicest","cutest","adorable","beautifully","amusing","positive vibes",
            "heartwarming","uplifting","fantasy","sunny","brilliantly","fascinating","thrilled",
            "mindblowing","fire","goat","legendary","elite","dope","lit","satisfying","peace",
            "comfy","safe","secure","rewarding","graceful","elegant","masterpiece","stunning",
            "breathtaking","gorgeous","phenomenal","marvelous","wonderous","perfectly","precious",
            "glorious","outstandingly","radiant","exquisite","heartfelt","vibe","loving it",
            "thank u","tysm","yayyy","appreciated","flawless","adoring","sparkling","winning streak"
    ));

    private static final Set<String> NEGATIVE_WORDS = new HashSet<>(Arrays.asList(
            "bad","terrible","awful","horrible","worse","worst","hate","angry","mad","upset","annoy",
            "annoyed","dislike","disappointed","sad","depressing","depressed","cry","crying","problem",
            "issue","error","fail","failure","broken","bug","bugs","crash","crashed","lag","laggy","slow",
            "stuck","boring","bored","tired","frustrated","frustrating","pain","painful","useless",
            "worried","irritating","irritated","mess","messy","disaster","unhappy","trash","garbage",
            "waste","nonsense","sucks","sucked","terribly","awfully","poor","lame","meh","noob","glitch",
            "glitched","buggy","corrupt","corrupted","doesn't work","didn't work","unusable","problematic",
            "dumb","stupid","idiot","useless","lagging","slowdown","broken feature","freezing","freeze",
            "crashing","bugged","hate this","not good","not working","badly","bad experience","worst ever",
            "awful app","wasting time","horrendous","pathetic","ridiculous","foolish","dissatisfied",
            "terrifying","horrified","scared","fear","fearful","nervous","anxious","anxiety","regret",
            "ashamed","embarrassed","jealous","angst","lonely","alone","hurt","betrayed","ignored",
            "neglected","confused","lost","miserable","sorrow","sorrowful","despair","hopeless",
            "unfortunate","disaster","catastrophe","tragic","painfully","annoying","irritation",
            "rage","raging","furious","brokenness","insecure","stupid bug","data lost","freeze issue",
            "crappy","broken update","nasty","offensive","insulting","toxic","rude","harsh","hatefully",
            "messed up","unacceptable","terrifyingly bad","trash app","garbage performance","lag issue",
            "crash issue","fails","unfriendly","confusing","unclear","nonsense","garbled","janky",
            "clunky","glitchy","unstable","regrettable","bug-filled","slow af","broken af","hate u"
    ));

    public static void init(Context ctx) {
        synchronized (LOCK) {
            if (initialized) return;
            try {
                appContext = ctx.getApplicationContext();
                dataFile = new File(appContext.getFilesDir(), FILE_NAME);
                if (!dataFile.exists()) {
                    // create empty array file
                    try (FileWriter fw = new FileWriter(dataFile)) {
                        fw.write(new JSONArray().toString());
                    }
                }
                // load existing content
                loadFromFile();
                initialized = true;
                AppLogger.getInstance().log("UserBehaviorPredictor initialized, file=" + dataFile.getAbsolutePath());
            } catch (Exception e) {
                AppLogger.getInstance().log("UserBehaviorPredictor init error: " + e.getMessage());
            }
        }
    }

    private static void loadFromFile() {
        synchronized (LOCK) {
            try {
                if (dataFile.exists()) {
                    byte[] bytes = Files.readAllBytes(dataFile.toPath());
                    String content = new String(bytes);
                    if (content == null || content.trim().isEmpty()) {
                        questionsArray = new JSONArray();
                    } else {
                        questionsArray = new JSONArray(content);
                    }
                } else {
                    questionsArray = new JSONArray();
                }
            } catch (Exception e) {
                AppLogger.getInstance().log("UserBehaviorPredictor load error: " + e.getMessage());
                questionsArray = new JSONArray();
            }
        }
    }

    public static void recordQuestion(String question) {
        recordQuestion(question, System.currentTimeMillis());
    }

    public static void recordQuestion(String question, long timestamp) {
        // Run storage on background executor to avoid blocking UI
        try {
            AppStartupInitializer.getBackgroundExecutor().submit(() -> {
                synchronized (LOCK) {
                    try {
                        if (!initialized) {
                            if (appContext == null) return;
                            init(appContext);
                        }
                        JSONObject obj = new JSONObject();
                        obj.put("question", question);
                        obj.put("timestamp", timestamp);
                        questionsArray.put(obj);

                        // Keep file reasonably bounded: cap at 2000 entries
                        if (questionsArray.length() > 2000) {
                            JSONArray newArr = new JSONArray();
                            int start = questionsArray.length() - 2000;
                            for (int i = start; i < questionsArray.length(); i++) {
                                newArr.put(questionsArray.get(i));
                            }
                            questionsArray = newArr;
                        }

                        try (FileWriter fw = new FileWriter(dataFile, false)) {
                            fw.write(questionsArray.toString());
                        } catch (IOException ioe) {
                            AppLogger.getInstance().log("UserBehaviorPredictor write error: " + ioe.getMessage());
                        }

                    } catch (JSONException je) {
                        AppLogger.getInstance().log("UserBehaviorPredictor json error: " + je.getMessage());
                    }
                }
            });
        } catch (Exception e) {
            AppLogger.getInstance().log("UserBehaviorPredictor submit error: " + e.getMessage());
        }
    }

    public static void predictAndLog() {
        try {
            AppStartupInitializer.getBackgroundExecutor().submit(() -> {
                synchronized (LOCK) {
                    try {
                        if (!initialized) {
                            if (appContext == null) return;
                            init(appContext);
                        }

                        int total = questionsArray.length();
                        int window = Math.min(100, total);
                        int start = Math.max(0, total - window);

                        Map<String, Integer> keywordCount = new HashMap<>();
                        int posScore = 0, negScore = 0;

                        for (int i = start; i < total; i++) {
                            JSONObject obj = questionsArray.optJSONObject(i);
                            if (obj == null) continue;
                            String q = obj.optString("question", "");
                            List<String> tokens = tokenize(q);
                            for (String t : tokens) {
                                if (t.length() < 3) continue;
                                if (STOPWORDS.contains(t)) continue;
                                keywordCount.put(t, keywordCount.getOrDefault(t, 0) + 1);
                                if (POSITIVE_WORDS.contains(t)) posScore++;
                                if (NEGATIVE_WORDS.contains(t)) negScore++;
                            }
                        }

                        // get top keywords (top 3)
                        List<Map.Entry<String, Integer>> list = new ArrayList<>(keywordCount.entrySet());
                        list.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));
                        List<String> topK = new ArrayList<>();
                        for (int i = 0; i < Math.min(3, list.size()); i++) topK.add(list.get(i).getKey());

                        String predictedTopic = topK.isEmpty() ? "general" : topK.get(0);
                        String predictedPhrase = "Likely next topic: " + predictedTopic;

                        String mood = "neutral";
                        int diff = posScore - negScore;
                        if (diff > 3) mood = "positive";
                        else if (diff < -3) mood = "negative";

                        JSONObject logObj = new JSONObject();
                        logObj.put("predictedTopic", predictedTopic);
                        logObj.put("topKeywords", new JSONArray(topK));
                        logObj.put("mood", mood);
                        logObj.put("posScore", posScore);
                        logObj.put("negScore", negScore);
                        logObj.put("historySize", total);

                        AppLogger.getInstance().log("UserBehaviorPredictor: " + logObj.toString());
                        Log.i(TAG, "Prediction logged: " + logObj.toString());
                    } catch (Exception e) {
                        AppLogger.getInstance().log("UserBehaviorPredictor predict error: " + e.getMessage());
                    }
                }
            });
        } catch (Exception e) {
            AppLogger.getInstance().log("UserBehaviorPredictor predict submit error: " + e.getMessage());
        }
    }

    private static List<String> tokenize(String text) {
        if (text == null) return Collections.emptyList();
        text = text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ");
        String[] parts = text.split("\\s+");
        List<String> out = new ArrayList<>();
        for (String p : parts) {
            p = p.trim();
            if (p.isEmpty()) continue;
            out.add(p);
        }
        return out;
    }
}

