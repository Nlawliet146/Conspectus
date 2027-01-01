package app.conspectus;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Picks a group and a short name from a few words, on the phone, with word lists. */
final class Sorter {
    static final String UNSORTED = "To sort";
    static final int MAX_NAME_WORDS = 5;

    private static final Map<String, String> EMOJI = new LinkedHashMap<String, String>();
    private static final Map<String, String> WORD_GROUP = new HashMap<String, String>();
    private static final Set<String> PLACES = new HashSet<String>();
    private static final Set<String> TRIP_WORDS = set("trip travel tour trek trekking hike itinerary guide hotel hotels stay stays resort hostel homestay camping roadtrip vacation holiday honeymoon flight visa places backpacking beach waterfall");
    private static final Set<String> FILLER = set("a an the and or but of to in on at for from with by is are was were be been am i me my we our you your he she they them his her their it its this that these those"
        + " going go goes went gone visiting visit someone somebody guy girl man woman person people friend friends reel reels video insta instagram about how what when where which who why very really so just some"
        + " like into out up as if can could will would should do does did doing has have had get got getting there here then than too also all any more most one near"
        + " link bio follow save share comment like tag viral trending explore fyp foryou foryoupage reelsinstagram explorepage instagood instadaily"
        + " ka ki ke ko se mein hai hain aur ek ye yeh wo woh kaise kya tha thi");

    static {
        group("Travel", "\u2708\uFE0F", "trip travel traveling travelling traveller traveler tour tourist trek trekking hike hiking itinerary hotel hotels stay resort hostel homestay camping camp roadtrip vacation holiday holidays honeymoon flight flights airport visa passport backpacking beach beaches waterfall mountain mountains pahad snowfall island sightseeing ghumne yatra train temple fort safari");
        group("Food", "\uD83C\uDF5C", "food foodie recipe recipes cook cooking bake baking cafe restaurant restaurants dhaba biryani paneer pizza burger momos momo dosa chaat maggi cake dessert breakfast lunch dinner snack snacks chicken curry noodles pasta chai tea coffee thali khana eat eating spicy sweet mithai kitchen airfryer dish chutney sandwich salad smoothie");
        group("Fitness", "\uD83D\uDCAA", "fitness gym workout workouts exercise exercises abs cardio yoga pushup pushups pullups squat squats deadlift muscle protein weightloss fat diet running run marathon stretching stretch kasrat bulking cutting biceps chest posture pilates calories");
        group("Style", "\uD83D\uDC57", "fashion style outfit outfits dress saree lehenga kurta shirt sneakers shoes jeans makeup skincare skin hair hairstyle haircut beard mehndi nails lipstick serum sunscreen perfume jewellery jewelry grooming thrift");
        group("Tech", "\uD83D\uDCBB", "tech ai chatgpt claude gemini coding code programming python java javascript android iphone app apps website websites laptop phone gadget gadgets software developer excel shortcut shortcuts prompt prompts robot gaming pc camera");
        group("Money", "\uD83D\uDCB0", "money finance invest investing investment stock stocks sip mutual fund funds trading crypto bitcoin tax saving savings salary budget loan credit business startup income sidehustle freelancing realestate paisa insurance");
        group("Learning", "\uD83D\uDCDA", "learn learning study studying exam exams upsc jee neet english vocabulary grammar history science math maths book books course courses facts fact career interview resume college university lecture tutorial psychology language");
        group("Home", "\uD83C\uDFE0", "home house decor interior room bedroom diy furniture garden gardening plants plant cleaning organize organizing storage craft crafts balcony lamp paint");
        group("Music", "\uD83C\uDFB5", "music song songs singing singer guitar piano dance dancing choreography cover lyrics concert rap beat gaana bhajan dj");
        group("Funny", "\uD83D\uDE02", "funny comedy meme memes joke jokes prank standup hilarious lol roast mazak cat cats dog dogs");
        group("Motivation", "\uD83D\uDD25", "motivation motivational inspire inspiring inspiration mindset success discipline habits habit quotes quote goals productivity meditation mindfulness");
        EMOJI.put(UNSORTED, "\uD83D\uDCCC");

        for (String p : ("shimla,manali,goa,kashmir,srinagar,gulmarg,pahalgam,leh,ladakh,spiti,kasol,dharamshala,mcleodganj,dalhousie,kullu,himachal,uttarakhand,rishikesh,haridwar,mussoorie,nainital,dehradun,auli,kedarnath,badrinath,jaipur,udaipur,jaisalmer,jodhpur,pushkar,rajasthan,agra,varanasi,lucknow,ayodhya,delhi,gurgaon,noida,mumbai,pune,lonavala,mahabaleshwar,alibaug,bangalore,bengaluru,mysore,mysuru,coorg,hampi,gokarna,chikmagalur,ooty,kodaikanal,chennai,pondicherry,puducherry,hyderabad,kerala,munnar,alleppey,wayanad,kochi,varkala,kolkata,darjeeling,sikkim,gangtok,meghalaya,shillong,cherrapunji,assam,guwahati,kaziranga,tawang,arunachal,nagaland,andaman,lakshadweep,gujarat,ahmedabad,kutch,amritsar,chandigarh,indore,bhopal,odisha,puri,"
            + "india,nepal,kathmandu,pokhara,bhutan,srilanka,maldives,dubai,thailand,bangkok,phuket,krabi,bali,indonesia,vietnam,hanoi,singapore,malaysia,japan,tokyo,kyoto,osaka,korea,seoul,china,turkey,istanbul,cappadocia,georgia,tbilisi,baku,egypt,cairo,kenya,paris,france,london,scotland,switzerland,zurich,interlaken,italy,rome,venice,milan,spain,barcelona,greece,santorini,amsterdam,iceland,norway,germany,berlin,prague,portugal,lisbon,austria,vienna,budapest,europe,york,california,hawaii,canada,toronto,australia,sydney,zealand").split(",")) PLACES.add(p);
    }

    private Sorter() {}

    static final class Guess {
        final String group, name;
        Guess(String group, String name) { this.group = group; this.name = name; }
    }

    static List<String> defaultGroups() { return new ArrayList<String>(EMOJI.keySet()); }

    static String emoji(String group) {
        String e = EMOJI.get(group);
        return e != null ? e : "\uD83D\uDCC1";
    }

    /** @param learned word -> (group -> times the user filed that word there) */
    static Guess guess(String text, Map<String, Map<String, Integer>> learned) {
        List<String> words = words(text);
        Map<String, Integer> score = new HashMap<String, Integer>();
        boolean place = false;
        for (String w : new HashSet<String>(words)) {
            if (PLACES.contains(w)) { place = true; add(score, "Travel", 2); }
            String g = WORD_GROUP.get(w);
            if (g != null) add(score, g, 3);
            Map<String, Integer> votes = learned == null ? null : learned.get(w);
            if (votes != null) for (Map.Entry<String, Integer> v : votes.entrySet())
                add(score, v.getKey(), 4 * Math.min(3, v.getValue()));
        }
        String best = UNSORTED;
        int top = 0;
        // Sorted so that a tie always gives the same answer.
        List<String> names = new ArrayList<String>(score.keySet());
        Collections.sort(names);
        for (String g : names) if (score.get(g) > top) { top = score.get(g); best = g; }
        return new Guess(best, name(words, best, place));
    }

    private static String name(List<String> words, String group, boolean place) {
        List<String> kept = new ArrayList<String>();
        boolean tripWord = false;
        int limit = MAX_NAME_WORDS;
        for (String w : words) {
            if (FILLER.contains(w) || kept.contains(w)) continue;
            if (kept.size() < limit) {
                kept.add(w);
                if (TRIP_WORDS.contains(w)) tripWord = true;
            } else if (PLACES.contains(w)) {
                // A place is what people search for, so never cut it off a long caption.
                boolean has = false;
                for (String k : kept) if (PLACES.contains(k)) has = true;
                if (!has) { kept.add(0, w); kept.remove(kept.size() - 1); }
            }
        }
        if (kept.isEmpty()) return "";
        if (place && group.equals("Travel") && !tripWord && kept.size() < limit) kept.add("trip");
        StringBuilder out = new StringBuilder();
        for (String w : kept) {
            if (out.length() > 0) out.append(' ');
            int first = w.codePointAt(0), n = Character.charCount(first);
            if (w.equals("ai") || w.equals("diy") || w.equals("sip") || w.equals("upsc") || w.equals("jee") || w.equals("neet") || w.equals("dj") || w.equals("pc"))
                out.append(w.toUpperCase(Locale.ROOT));
            else out.appendCodePoint(Character.toTitleCase(first)).append(w.substring(n));
        }
        return out.toString();
    }

    /** Lower-case words; hashtags keep their text, links and emoji go. */
    static List<String> words(String text) {
        List<String> out = new ArrayList<String>();
        if (text == null) return out;
        String clean = ReelLink.textWithoutLinks(text).replaceAll("@[\\w.]+", " ").toLowerCase(Locale.ROOT)
            .replaceAll("(?<=\\p{L})['\u2019](?=\\p{L})", "")
            .replaceAll("\\bsri lanka\\b", "srilanka").replaceAll("\\broad trip\\b", "roadtrip");
        for (String w : clean.split("[^\\p{L}\\p{M}\\p{N}]+")) if (!w.isEmpty()) out.add(w);
        return out;
    }

    /** Words worth remembering when the user corrects the group. */
    static Set<String> learnable(String text) {
        Set<String> s = new HashSet<String>();
        for (String w : words(text)) if (w.length() > 2 && !FILLER.contains(w)) s.add(w);
        return s;
    }

    private static void group(String name, String emoji, String words) {
        EMOJI.put(name, emoji);
        for (String w : words.split(" ")) if (!WORD_GROUP.containsKey(w)) WORD_GROUP.put(w, name);
    }
    private static void add(Map<String, Integer> m, String k, int v) { Integer o = m.get(k); m.put(k, (o == null ? 0 : o) + v); }
    private static Set<String> set(String s) { return new HashSet<String>(Arrays.asList(s.split(" "))); }
}
