package app.conspectus.sorting;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The built-in groups and the words that point to them. Add words here to improve sorting. */
public final class Groups {
    /** Where a reel waits when nothing says what it is about. */
    public static final String UNSORTED = "To sort";

    /** Too broad to help in a name or a tag when the group already says it. */
    static final Set<String> GENERIC = set("travel traveling travelling traveller traveler food foodie fitness fashion style tech money music motivation motivational funny app apps learn learning home eat eating");

    static final Map<String, String> EMOJI = new LinkedHashMap<String, String>();
    static final Map<String, String> WORD_GROUP = new HashMap<String, String>();
    static final Set<String> PLACES = new HashSet<String>();
    static final Set<String> TRIP_WORDS = set("trip travel tour trek trekking hike itinerary guide hotel hotels stay stays resort hostel homestay camping roadtrip vacation holiday honeymoon flight visa places backpacking beach waterfall");
    static final Set<String> FILLER = set("a an the and or but of to in on at for from with by is are was were be been am i me my we our you your he she they them his her their it its this that these those"
        + " going go goes went gone visiting visit someone somebody guy girl man woman person people friend friends reel reels video insta instagram about how what when where which who why very really so just some"
        + " like into out up as if can could will would should do does did doing has have had get got getting there here then than too also all any more most one near"
        + " pov breaking news under over youre theyre finally wait watch link bio follow dm part must save share comment like tag viral trending explore fyp foryou foryoupage reelsinstagram explorepage instagood instadaily"
        + " ka ki ke ko se mein hai hain aur ek ye yeh wo woh kaise kya tha thi");

    static {
        group("Travel", "\u2708\uFE0F", "trip travel traveling travelling traveller traveler tour tourist trek trekking hike hiking itinerary hotel hotels stay resort hostel homestay camping camp roadtrip vacation holiday holidays honeymoon flight flights airport visa passport backpacking beach beaches waterfall mountain mountains pahad snowfall island sightseeing ghumne yatra train temple fort safari tunnel traffic roads bridge");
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

        for (String p : ("atal,rohtang,sissu,keylong,jibhi,tirthan,triund,kufri,chail,kasauli,narkanda,chitkul,kinnaur,lansdowne,chopta,tungnath,mukteshwar,almora,kausani,zanskar,pangong,nubra,sonmarg,gangotri,yamunotri,dwarka,somnath,khajuraho,tirupati,rameswaram,kanyakumari,vagamon,thekkady,ziro,"
            + "shimla,manali,goa,kashmir,srinagar,gulmarg,pahalgam,leh,ladakh,spiti,kasol,dharamshala,mcleodganj,dalhousie,kullu,himachal,uttarakhand,rishikesh,haridwar,mussoorie,nainital,dehradun,auli,kedarnath,badrinath,jaipur,udaipur,jaisalmer,jodhpur,pushkar,rajasthan,agra,varanasi,lucknow,ayodhya,delhi,gurgaon,noida,mumbai,pune,lonavala,mahabaleshwar,alibaug,bangalore,bengaluru,mysore,mysuru,coorg,hampi,gokarna,chikmagalur,ooty,kodaikanal,chennai,pondicherry,puducherry,hyderabad,kerala,munnar,alleppey,wayanad,kochi,varkala,kolkata,darjeeling,sikkim,gangtok,meghalaya,shillong,cherrapunji,assam,guwahati,kaziranga,tawang,arunachal,nagaland,andaman,lakshadweep,gujarat,ahmedabad,kutch,amritsar,chandigarh,indore,bhopal,odisha,puri,"
            + "india,nepal,kathmandu,pokhara,bhutan,srilanka,maldives,dubai,thailand,bangkok,phuket,krabi,bali,indonesia,vietnam,hanoi,singapore,malaysia,japan,tokyo,kyoto,osaka,korea,seoul,china,turkey,istanbul,cappadocia,georgia,tbilisi,baku,egypt,cairo,kenya,paris,france,london,scotland,switzerland,zurich,interlaken,italy,rome,venice,milan,spain,barcelona,greece,santorini,amsterdam,iceland,norway,germany,berlin,prague,portugal,lisbon,austria,vienna,budapest,europe,york,california,hawaii,canada,toronto,australia,sydney,zealand").split(",")) PLACES.add(p);
    }

    /** What the picture labeller calls things, per group. Only telling things: a person or the sky says nothing. */
    private static final Map<String, String> THING_GROUP = new HashMap<String, String>();
    private static final int MIN_THINGS = 2;

    static {
        things("Travel", "Mountain,Beach,Glacier,Waterfall,Lake,River,Camping,Backpacking,Airplane,Airliner,Desert,Castle,Palace,Monument,Canyon,Vacation,Ruins,Snorkeling,Rafting,Lighthouse,Himalayan,Dune,Volcano,Sled,Skiing,Passport,Cliff");
        things("Food", "Food,Cuisine,Meal,Pizza,Cake,Bread,Coffee,Cappuccino,Fast food,Vegetable,Fruit,Juice,Cheeseburger,Hot dog,Sushi,Couscous,Pie,Gelato,Lunch,Supper,Bento,Pho,Cookie,Icing,Cookware and bakeware,Eating,Menu");
        things("Fitness", "Muscle,Gymnastics,Marathon,Running");
        things("Style", "Dress,Sari,Lipstick,Eyelash,Jewellery,Necklace,Bangle,Bracelet,Sneakers,Handbag,Gown,Nail,Denim,Outerwear");
        things("Tech", "Computer,Mobile phone,Web page,Television");
        things("Learning", "Whiteboard,Blackboard,School,Class");
        things("Home", "Couch,Cabinetry,Bedroom,Curtain,Pillow,Shelf,Flowerpot,Lampshade,Countertop,Bathroom,Loveseat");
        things("Music", "Musical instrument,Piano,Concert,Singer,Dance,Musician,Deejay,Song,Musical");
    }

    private static void things(String group, String names) { for (String n : names.split(",")) THING_GROUP.put(n, group); }

    /** The group most of these things point to, or null. One thing alone is too weak a hint, and so is a tie. */
    static String ofThings(List<String> things) {
        Map<String, Integer> count = new HashMap<String, Integer>();
        for (String t : things) if (THING_GROUP.containsKey(t)) count.merge(THING_GROUP.get(t), 1, Integer::sum);
        String best = null;
        int top = MIN_THINGS - 1;
        for (Map.Entry<String, Integer> e : count.entrySet()) {
            if (e.getValue() > top) { top = e.getValue(); best = e.getKey(); }
            else if (e.getValue() == top) best = null;
        }
        return best;
    }

    private Groups() {}

    public static List<String> builtIn() { return new ArrayList<String>(EMOJI.keySet()); }

    public static String emoji(String group) {
        String e = EMOJI.get(group);
        return e != null ? e : "\uD83D\uDCC1";
    }

    private static void group(String name, String emoji, String words) {
        EMOJI.put(name, emoji);
        for (String w : words.split(" ")) if (!WORD_GROUP.containsKey(w)) WORD_GROUP.put(w, name);
    }
    private static Set<String> set(String s) { return new HashSet<String>(Arrays.asList(s.split(" "))); }
}
